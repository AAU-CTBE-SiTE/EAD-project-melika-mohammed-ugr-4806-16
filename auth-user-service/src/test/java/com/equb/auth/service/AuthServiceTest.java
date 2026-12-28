package com.equb.auth.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.equb.auth.dto.LoginRequest;
import com.equb.auth.dto.RegisterRequest;
import com.equb.auth.dto.UserResponse;
import com.equb.auth.entity.Role;
import com.equb.auth.entity.User;
import com.equb.auth.exception.InvalidCredentialsException;
import com.equb.auth.exception.UsernameTakenException;
import com.equb.auth.repository.UserRepository;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private JwtService jwtService;

    // The real encoder, with the lowest strength so the tests are fast.
    private final PasswordEncoder passwordEncoder = new BCryptPasswordEncoder(4);

    private AuthService authService;

    @BeforeEach
    void setUp() {
        authService = new AuthService(userRepository, passwordEncoder, jwtService);
    }

    @Test
    void registerSavesAUserWithTheUserRoleAndAHashedPassword() {
        when(userRepository.save(any(User.class))).thenAnswer(call -> call.getArgument(0));

        UserResponse response = authService.register(new RegisterRequest("abel", "password123"));

        ArgumentCaptor<User> saved = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(saved.capture());
        assertThat(saved.getValue().getUsername()).isEqualTo("abel");
        assertThat(saved.getValue().getRole()).isEqualTo(Role.USER);
        assertThat(saved.getValue().getPasswordHash()).isNotEqualTo("password123");
        assertThat(passwordEncoder.matches("password123", saved.getValue().getPasswordHash())).isTrue();
        assertThat(response.username()).isEqualTo("abel");
        assertThat(response.role()).isEqualTo(Role.USER);
    }

    @Test
    void registerFailsWhenTheUsernameIsTaken() {
        when(userRepository.existsByUsername("abel")).thenReturn(true);

        assertThatThrownBy(() -> authService.register(new RegisterRequest("abel", "password123")))
                .isInstanceOf(UsernameTakenException.class);
        verify(userRepository, never()).save(any());
    }

    @Test
    void registerFailsWhenAnotherRequestTakesTheUsernameFirst() {
        when(userRepository.save(any(User.class))).thenThrow(new DataIntegrityViolationException("unique"));

        assertThatThrownBy(() -> authService.register(new RegisterRequest("abel", "password123")))
                .isInstanceOf(UsernameTakenException.class);
    }

    @Test
    void loginReturnsATokenWhenThePasswordIsRight() {
        User user = new User("abel", passwordEncoder.encode("password123"), Role.USER);
        when(userRepository.findByUsername("abel")).thenReturn(Optional.of(user));
        when(jwtService.createToken(user)).thenReturn("the-token");

        assertThat(authService.login(new LoginRequest("abel", "password123")).token()).isEqualTo("the-token");
    }

    @Test
    void loginFailsWhenThePasswordIsWrong() {
        User user = new User("abel", passwordEncoder.encode("password123"), Role.USER);
        when(userRepository.findByUsername("abel")).thenReturn(Optional.of(user));

        assertThatThrownBy(() -> authService.login(new LoginRequest("abel", "wrong-password")))
                .isInstanceOf(InvalidCredentialsException.class);
        verify(jwtService, never()).createToken(any());
    }

    @Test
    void loginFailsWhenTheUserDoesNotExist() {
        when(userRepository.findByUsername("nobody")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> authService.login(new LoginRequest("nobody", "password123")))
                .isInstanceOf(InvalidCredentialsException.class);
    }
}
