package com.equb.auth.dto;

import static org.assertj.core.api.Assertions.assertThat;

import jakarta.validation.Validation;
import jakarta.validation.Validator;
import org.junit.jupiter.api.Test;

class RegisterRequestTest {

    private final Validator validator = Validation.buildDefaultValidatorFactory().getValidator();

    private boolean isValid(String username, String password) {
        return validator.validate(new RegisterRequest(username, password)).isEmpty();
    }

    @Test
    void acceptsANormalUser() {
        assertThat(isValid("abel", "password123")).isTrue();
    }

    @Test
    void rejectsAUsernameWithSpaces() {
        assertThat(isValid("abel ", "password123")).isFalse();
    }

    @Test
    void rejectsAPasswordLongerThanTheBcryptLimitOf72Bytes() {
        assertThat(isValid("abel", "a".repeat(72))).isTrue();
        assertThat(isValid("abel", "a".repeat(73))).isFalse();
        // One Amharic letter is 3 bytes, so 25 letters are 75 bytes.
        assertThat(isValid("abel", "ሀ".repeat(24))).isTrue();
        assertThat(isValid("abel", "ሀ".repeat(25))).isFalse();
    }
}
