package com.equb.auth.dto;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.nio.charset.StandardCharsets;

// It has no role field, so a client cannot ask to be an ADMIN.
public record RegisterRequest(
        @NotBlank
        @Size(min = 3, max = 50)
        @Pattern(regexp = "\\S*", message = "must not contain spaces")
        String username,

        @NotBlank
        @Size(min = 8, max = 72)
        String password) {

    // BCrypt accepts at most 72 bytes, and one Amharic letter is 3 bytes.
    @AssertTrue(message = "password must be at most 72 bytes")
    public boolean isPasswordWithinBcryptLimit() {
        return password == null || password.getBytes(StandardCharsets.UTF_8).length <= 72;
    }
}
