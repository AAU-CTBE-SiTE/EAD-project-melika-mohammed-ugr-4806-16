package com.equb.auth.dto;

import com.equb.auth.entity.Role;
import com.equb.auth.entity.User;

// What the client may see. It has no password hash.
public record UserResponse(Long id, String username, Role role) {

    public static UserResponse from(User user) {
        return new UserResponse(user.getId(), user.getUsername(), user.getRole());
    }
}
