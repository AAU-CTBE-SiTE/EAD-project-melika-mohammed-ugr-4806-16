package com.equb.auth.controller;

import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.equb.auth.config.SecurityConfig;
import com.equb.auth.config.SecurityErrorHandler;
import com.equb.auth.dto.PageResponse;
import com.equb.auth.dto.UserResponse;
import com.equb.auth.entity.Role;
import com.equb.auth.entity.User;
import com.equb.auth.service.JwtService;
import com.equb.auth.service.UserService;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

// Uses real signed tokens, so the decoder and the role converter are tested too.
@WebMvcTest(UserController.class)
@Import({SecurityConfig.class, SecurityErrorHandler.class, JwtService.class})
class UserControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JwtService jwtService;

    @MockitoBean
    private UserService userService;

    private ResultActions getAs(Role role, String path) throws Exception {
        User user = new User("abebe", "hash", role);
        ReflectionTestUtils.setField(user, "id", 7L);
        return mockMvc.perform(get(path).header(HttpHeaders.AUTHORIZATION, "Bearer " + jwtService.createToken(user)));
    }

    @ParameterizedTest
    @ValueSource(strings = {"/api/users", "/api/users/me"})
    void noTokenReturns401WithAProblemDetail(String path) throws Exception {
        mockMvc.perform(get(path))
                .andExpect(status().isUnauthorized())
                .andExpect(header().string(HttpHeaders.WWW_AUTHENTICATE, "Bearer"))
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(401))
                .andExpect(jsonPath("$.detail").isNotEmpty());
    }

    @Test
    void brokenTokenReturns401WithAProblemDetail() throws Exception {
        mockMvc.perform(get("/api/users/me").header(HttpHeaders.AUTHORIZATION, "Bearer not-a-token"))
                .andExpect(status().isUnauthorized())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(401));
    }

    @Test
    void meReturnsTheUserFromTheToken() throws Exception {
        getAs(Role.USER, "/api/users/me")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(7))
                .andExpect(jsonPath("$.username").value("abebe"))
                .andExpect(jsonPath("$.role").value("USER"));
    }

    @Test
    void userCannotListUsers() throws Exception {
        getAs(Role.USER, "/api/users")
                .andExpect(status().isForbidden())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(403))
                .andExpect(jsonPath("$.detail").isNotEmpty());
        verifyNoInteractions(userService);
    }

    @Test
    void adminListsUsersWithTheDefaultPage() throws Exception {
        when(userService.findUsers(null, 0, 20)).thenReturn(
                new PageResponse<>(List.of(new UserResponse(1L, "admin", Role.ADMIN)), 0, 20, 1, 1));

        getAs(Role.ADMIN, "/api/users")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].username").value("admin"))
                .andExpect(jsonPath("$.totalElements").value(1));
    }

    @Test
    void adminChoosesThePageAndTheRole() throws Exception {
        when(userService.findUsers(Role.USER, 2, 5)).thenReturn(new PageResponse<>(List.of(), 2, 5, 3, 1));

        getAs(Role.ADMIN, "/api/users?page=2&size=5&role=USER")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.page").value(2));
    }

    @ParameterizedTest
    @ValueSource(strings = {"page=-1", "size=0", "size=101", "role=BOSS"})
    void wrongParametersReturn400(String query) throws Exception {
        getAs(Role.ADMIN, "/api/users?" + query)
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON));
        verifyNoInteractions(userService);
    }
}
