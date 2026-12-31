package com.equb.auth.controller;

import com.equb.auth.dto.PageResponse;
import com.equb.auth.dto.UserResponse;
import com.equb.auth.entity.Role;
import com.equb.auth.service.UserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@Tag(name = "Users")
@RequestMapping("/api/users")
public class UserController {

    private final UserService userService;

    public UserController(UserService userService) {
        this.userService = userService;
    }

    // The signature of the token was already checked, so its values can be trusted.
    @Operation(summary = "Show the logged-in user")
    @ApiResponse(responseCode = "200", description = "OK")
    @ApiResponse(responseCode = "401", description = "The token is missing, wrong or expired")
    @GetMapping("/me")
    public UserResponse me(@AuthenticationPrincipal Jwt jwt) {
        return new UserResponse(
                Long.valueOf(jwt.getSubject()),
                jwt.getClaimAsString("username"),
                Role.valueOf(jwt.getClaimAsString("role")));
    }

    @Operation(summary = "List all users",
            description = "ADMIN only. Can be filtered by role.")
    @ApiResponse(responseCode = "200", description = "OK")
    @ApiResponse(responseCode = "400", description = "A filter or page value is not valid")
    @ApiResponse(responseCode = "401", description = "The token is missing, wrong or expired")
    @ApiResponse(responseCode = "403", description = "Only an ADMIN can do this")
    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
    public PageResponse<UserResponse> list(
            @RequestParam(required = false) Role role,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        return userService.findUsers(role, page, size);
    }
}
