package com.equb.auth;

import static org.assertj.core.api.Assertions.assertThat;

import com.equb.auth.dto.LoginRequest;
import com.equb.auth.dto.LoginResponse;
import com.equb.auth.dto.RegisterRequest;
import com.equb.auth.dto.UserResponse;
import com.equb.auth.entity.Role;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.http.HttpStatus;
import org.springframework.http.RequestEntity;
import org.springframework.http.ResponseEntity;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

// Starts the whole service with a real PostgreSQL in Docker, and calls it over HTTP.
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Testcontainers
class AuthFlowIntegrationTest {

    @Container
    @ServiceConnection
    static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>("postgres:16-alpine");

    @Autowired
    private TestRestTemplate http;

    @Test
    void registerThenLogInThenReadMe() {
        ResponseEntity<UserResponse> registered = http.postForEntity(
                "/api/auth/register", new RegisterRequest("hana", "password123"), UserResponse.class);
        assertThat(registered.getStatusCode()).isEqualTo(HttpStatus.CREATED);

        ResponseEntity<LoginResponse> login = http.postForEntity(
                "/api/auth/login", new LoginRequest("hana", "password123"), LoginResponse.class);
        assertThat(login.getStatusCode()).isEqualTo(HttpStatus.OK);

        ResponseEntity<UserResponse> me = http.exchange(
                RequestEntity.get("/api/users/me").headers(h -> h.setBearerAuth(login.getBody().token())).build(),
                UserResponse.class);
        assertThat(me.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(me.getBody()).isEqualTo(new UserResponse(registered.getBody().id(), "hana", Role.USER));
    }
}
