package com.equb.auth.config;

import com.equb.auth.entity.Role;
import com.equb.auth.entity.User;
import com.equb.auth.repository.UserRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

// Creates the test users once. On the next start they already exist, so nothing changes.
@Component
public class DemoUserLoader implements ApplicationRunner {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final String demoPassword;

    public DemoUserLoader(
            UserRepository userRepository,
            PasswordEncoder passwordEncoder,
            @Value("${app.demo.password}") String demoPassword) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.demoPassword = demoPassword;
    }

    @Override
    public void run(ApplicationArguments args) {
        createIfMissing("admin", Role.ADMIN);
        createIfMissing("abebe", Role.USER);
        createIfMissing("sara", Role.USER);
        createIfMissing("dawit", Role.USER);
    }

    private void createIfMissing(String username, Role role) {
        if (!userRepository.existsByUsername(username)) {
            userRepository.save(new User(username, passwordEncoder.encode(demoPassword), role));
        }
    }
}
