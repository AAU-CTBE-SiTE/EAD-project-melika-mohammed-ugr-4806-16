package com.equb.auth.dto;

import com.equb.auth.entity.Role;
import com.equb.auth.entity.User;
import io.swagger.v3.oas.annotations.media.Schema;

// What the client may see. It has no password hash.
public record UserResponse(
        @Schema(example = "2") Long id,
        @Schema(example = "abebe") String username,
        @Schema(example = "USER") Role role) {

    public static UserResponse from(User user) {
        return new UserResponse(user.getId(), user.getUsername(), user.getRole());
    }
}
