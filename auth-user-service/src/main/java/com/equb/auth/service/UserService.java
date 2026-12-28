package com.equb.auth.service;

import com.equb.auth.dto.PageResponse;
import com.equb.auth.dto.UserResponse;
import com.equb.auth.entity.Role;
import com.equb.auth.entity.User;
import com.equb.auth.repository.UserRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;

@Service
public class UserService {

    private final UserRepository userRepository;

    public UserService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    // role may be null, which means all roles.
    public PageResponse<UserResponse> findUsers(Role role, int page, int size) {
        // A fixed order, so that no user is repeated or missed between two pages.
        Pageable pageable = PageRequest.of(page, size, Sort.by("id"));
        Page<User> users = role == null
                ? userRepository.findAll(pageable)
                : userRepository.findByRole(role, pageable);
        return PageResponse.from(users.map(UserResponse::from));
    }
}
