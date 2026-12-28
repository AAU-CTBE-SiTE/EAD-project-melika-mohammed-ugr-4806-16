package com.equb.auth.service;

import com.equb.auth.dto.LoginRequest;
import com.equb.auth.dto.LoginResponse;
import com.equb.auth.dto.RegisterRequest;
import com.equb.auth.dto.UserResponse;
import com.equb.auth.entity.Role;
import com.equb.auth.entity.User;
import com.equb.auth.exception.InvalidCredentialsException;
import com.equb.auth.exception.UsernameTakenException;
import com.equb.auth.repository.UserRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    public AuthService(UserRepository userRepository, PasswordEncoder passwordEncoder, JwtService jwtService) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
    }

    public UserResponse register(RegisterRequest request) {
        if (userRepository.existsByUsername(request.username())) {
            throw new UsernameTakenException(request.username());
        }
        User user = new User(request.username(), passwordEncoder.encode(request.password()), Role.USER);
        try {
            return UserResponse.from(userRepository.save(user));
        } catch (DataIntegrityViolationException e) {
            // Two people sent the same username at the same moment. The unique column stopped the second one.
            throw new UsernameTakenException(request.username());
        }
    }

    public LoginResponse login(LoginRequest request) {
        User user = userRepository.findByUsername(request.username())
                .filter(found -> passwordEncoder.matches(request.password(), found.getPasswordHash()))
                .orElseThrow(InvalidCredentialsException::new);
        return new LoginResponse(jwtService.createToken(user));
    }
}
