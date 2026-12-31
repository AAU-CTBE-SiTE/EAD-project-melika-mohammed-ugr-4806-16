package com.equb.auth.controller;

import com.equb.auth.dto.LoginRequest;
import com.equb.auth.dto.LoginResponse;
import com.equb.auth.dto.RegisterRequest;
import com.equb.auth.dto.UserResponse;
import com.equb.auth.service.AuthService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@Tag(name = "Login and registration")
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @Operation(summary = "Create a new user account",
            description = "The new account always has the role USER.")
    @ApiResponse(responseCode = "201", description = "Created")
    @ApiResponse(responseCode = "400", description = "A field is not valid")
    @ApiResponse(responseCode = "409", description = "The username is already taken")
    @SecurityRequirements // Empty, so this endpoint needs no token.
    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    public UserResponse register(@Valid @RequestBody RegisterRequest request) {
        return authService.register(request);
    }

    @Operation(summary = "Log in and get a token",
            description = "Put the token in the Authorize window to call the other endpoints.")
    @ApiResponse(responseCode = "200", description = "OK")
    @ApiResponse(responseCode = "400", description = "A field is empty")
    @ApiResponse(responseCode = "401", description = "The username or the password is wrong")
    @SecurityRequirements // Empty, so this endpoint needs no token.
    @PostMapping("/login")
    public LoginResponse login(@Valid @RequestBody LoginRequest request) {
        return authService.login(request);
    }
}
