package com.equb.auth.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;

public record LoginRequest(
        @Schema(example = "abebe") @NotBlank String username,
        @Schema(example = "demo_password_123") @NotBlank String password) {
}
