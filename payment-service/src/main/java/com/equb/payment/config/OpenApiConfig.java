package com.equb.payment.config;

import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.enums.SecuritySchemeType;
import io.swagger.v3.oas.annotations.info.Info;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.security.SecurityScheme;
import io.swagger.v3.oas.annotations.servers.Server;
import io.swagger.v3.oas.models.media.Content;
import io.swagger.v3.oas.models.media.IntegerSchema;
import io.swagger.v3.oas.models.media.MediaType;
import io.swagger.v3.oas.models.media.ObjectSchema;
import io.swagger.v3.oas.models.media.Schema;
import io.swagger.v3.oas.models.media.StringSchema;
import java.util.LinkedHashMap;
import java.util.Map;
import org.springdoc.core.customizers.OpenApiCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpStatus;

// The server is the Gateway, because a browser cannot reach this service directly.
@Configuration
@OpenAPIDefinition(
        info = @Info(title = "payment-service", version = "1.0", description = "Records the payments of each round. An ADMIN confirms or rejects them."),
        servers = @Server(url = "http://localhost:8080", description = "API Gateway"),
        security = @SecurityRequirement(name = OpenApiConfig.BEARER))
@SecurityScheme(name = OpenApiConfig.BEARER, type = SecuritySchemeType.HTTP, scheme = "bearer", bearerFormat = "JWT",
        description = "The token from POST /api/auth/login")
public class OpenApiConfig {

    static final String BEARER = "bearerAuth";

    // Every error has the same form, so it is described once here. The example of each error uses its own code.
    @Bean
    public OpenApiCustomizer errorForm() {
        Schema<?> problem = new ObjectSchema()
                .addProperty("type", new StringSchema())
                .addProperty("title", new StringSchema())
                .addProperty("status", new IntegerSchema())
                .addProperty("detail", new StringSchema().description("What went wrong"))
                .addProperty("instance", new StringSchema().description("The path that was called"))
                .addProperty("errors", new ObjectSchema().additionalProperties(new StringSchema())
                        .description("Only for wrong fields: one message for each field"));
        return openApi -> {
            openApi.getComponents().addSchemas("Problem", problem);
            openApi.getPaths().forEach((path, item) -> item.readOperations().forEach(operation ->
                    operation.getResponses().forEach((code, response) -> {
                        if (code.startsWith("4") || code.startsWith("5")) {
                            boolean hasBody = operation.getRequestBody() != null;
                            response.setContent(new Content().addMediaType("application/problem+json", new MediaType()
                                    .schema(new Schema<>().$ref("#/components/schemas/Problem"))
                                    .example(errorExample(HttpStatus.valueOf(Integer.parseInt(code)), path,
                                            response.getDescription(), hasBody))));
                        }
                    })));
        };
    }

    // Only a request with a body has fields, so only its 400 has "errors".
    private static Map<String, Object> errorExample(HttpStatus status, String path, String detail, boolean hasBody) {
        boolean wrongField = status == HttpStatus.BAD_REQUEST && hasBody;
        Map<String, Object> example = new LinkedHashMap<>();
        example.put("type", "about:blank");
        example.put("title", status.getReasonPhrase());
        example.put("status", status.value());
        example.put("detail", wrongField ? "Some fields are not valid" : detail);
        example.put("instance", path.replace("{id}", "1"));
        if (wrongField) {
            example.put("errors", Map.of("amount", "must be exactly 1000.00"));
        }
        return example;
    }
}
