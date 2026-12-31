package com.equb.auth.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.nio.charset.StandardCharsets;

// It has no role field, so a client cannot ask to be an ADMIN.
public record RegisterRequest(
        @Schema(example = "abebe")
        @NotBlank
        @Size(min = 3, max = 50)
        @Pattern(regexp = "\\S*", message = "must not contain spaces")
        String username,

        @Schema(example = "demo_password_123")
        @NotBlank
        @Size(min = 8, max = 72)
        String password) {

    // BCrypt accepts at most 72 bytes, and one Amharic letter is 3 bytes.
    // Hidden in the API docs, because it is a check and not a field to send.
    @Schema(hidden = true)
    @AssertTrue(message = "password must be at most 72 bytes")
    public boolean isPasswordWithinBcryptLimit() {
        return password == null || password.getBytes(StandardCharsets.UTF_8).length <= 72;
    }
}
