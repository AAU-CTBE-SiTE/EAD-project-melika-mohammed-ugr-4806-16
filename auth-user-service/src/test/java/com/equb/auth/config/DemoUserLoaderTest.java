package com.equb.auth.config;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.equb.auth.entity.Role;
import com.equb.auth.entity.User;
import com.equb.auth.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

@ExtendWith(MockitoExtension.class)
class DemoUserLoaderTest {

    @Mock
    private UserRepository userRepository;

    private final PasswordEncoder passwordEncoder = new BCryptPasswordEncoder(4);

    private DemoUserLoader loader;

    @BeforeEach
    void setUp() {
        loader = new DemoUserLoader(userRepository, passwordEncoder, "demo-password");
    }

    @Test
    void createsOneAdminAndThreeMembersWithTheDemoPassword() {
        loader.run(null);

        ArgumentCaptor<User> saved = ArgumentCaptor.forClass(User.class);
        verify(userRepository, times(4)).save(saved.capture());
        assertThat(saved.getAllValues()).extracting(User::getUsername, User::getRole).containsExactlyInAnyOrder(
                tuple("admin", Role.ADMIN),
                tuple("abebe", Role.USER),
                tuple("sara", Role.USER),
                tuple("dawit", Role.USER));
        assertThat(saved.getAllValues())
                .allMatch(user -> passwordEncoder.matches("demo-password", user.getPasswordHash()));
    }

    @Test
    void doesNotTouchUsersThatAlreadyExist() {
        when(userRepository.existsByUsername(anyString())).thenReturn(true);

        loader.run(null);

        verify(userRepository, never()).save(any());
    }
}
