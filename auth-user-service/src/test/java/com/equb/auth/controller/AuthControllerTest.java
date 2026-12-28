package com.equb.auth.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.equb.auth.config.SecurityConfig;
import com.equb.auth.config.SecurityErrorHandler;
import com.equb.auth.dto.LoginResponse;
import com.equb.auth.dto.UserResponse;
import com.equb.auth.entity.Role;
import com.equb.auth.exception.InvalidCredentialsException;
import com.equb.auth.exception.UsernameTakenException;
import com.equb.auth.service.AuthService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

// Starts only the web layer. The settings come from src/test/resources/application.yml.
@WebMvcTest(AuthController.class)
@Import({SecurityConfig.class, SecurityErrorHandler.class})
class AuthControllerTest {

    private static final String VALID_BODY = """
            {"username": "abel", "password": "password123"}
            """;

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private AuthService authService;

    private ResultActions postJson(String path, String body) throws Exception {
        return mockMvc.perform(post(path).contentType(MediaType.APPLICATION_JSON).content(body));
    }

    @Test
    void registerReturns201WithoutAToken() throws Exception {
        when(authService.register(any())).thenReturn(new UserResponse(1L, "abel", Role.USER));

        postJson("/api/auth/register", VALID_BODY)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.role").value("USER"));
    }

    @Test
    void loginReturns200WithTheToken() throws Exception {
        when(authService.login(any())).thenReturn(new LoginResponse("the-token"));

        postJson("/api/auth/login", VALID_BODY)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").value("the-token"));
    }

    @Test
    void invalidFieldsReturn400WithOneMessagePerField() throws Exception {
        postJson("/api/auth/register", """
                {"username": "", "password": "short"}
                """)
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.errors.username").exists())
                .andExpect(jsonPath("$.errors.password").exists());
        verifyNoInteractions(authService);
    }

    @Test
    void emptyLoginReturns400() throws Exception {
        postJson("/api/auth/login", "{}").andExpect(status().isBadRequest());
        verifyNoInteractions(authService);
    }

    @Test
    void brokenJsonReturns400() throws Exception {
        postJson("/api/auth/login", "{not json")
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON));
    }

    @Test
    void wrongPasswordReturns401() throws Exception {
        when(authService.login(any())).thenThrow(new InvalidCredentialsException());

        postJson("/api/auth/login", VALID_BODY)
                .andExpect(status().isUnauthorized())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.detail").value("Wrong username or password"));
    }

    @Test
    void takenUsernameReturns409() throws Exception {
        when(authService.register(any())).thenThrow(new UsernameTakenException("abel"));

        postJson("/api/auth/register", VALID_BODY)
                .andExpect(status().isConflict())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.detail").value("Username 'abel' is already taken"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"/api/users", "/api/auth/other", "/actuator/metrics", "/"})
    void otherPathsReturn401WithoutAToken(String path) throws Exception {
        mockMvc.perform(get(path)).andExpect(status().isUnauthorized());
    }

    // These have no controller in this test, so 404 proves that security let them through.
    @ParameterizedTest
    @ValueSource(strings = {"/actuator/health", "/actuator/refresh", "/v3/api-docs", "/v3/api-docs/swagger-config"})
    void openPathsNeedNoToken(String path) throws Exception {
        mockMvc.perform(get(path)).andExpect(status().isNotFound());
    }
}
