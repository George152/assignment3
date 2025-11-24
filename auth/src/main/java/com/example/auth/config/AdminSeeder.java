package com.example.auth.config;

import com.example.auth.entity.Role;
import com.example.auth.entity.User;
import com.example.auth.repository.UserRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

/**
 * Seeds a default admin account when enabled. Controlled via
 * `seed.admin.enabled` (default false).
 */
@Component
public class AdminSeeder {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final boolean enabled;
    private final String username;
    private final String password;

    public AdminSeeder(
            UserRepository userRepository,
            PasswordEncoder passwordEncoder,
            @Value("${seed.admin.enabled:false}") boolean enabled,
            @Value("${seed.admin.username:admin}") String username,
            @Value("${seed.admin.password:admin123}") String password) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.enabled = enabled;
        this.username = username;
        this.password = password;
    }

    @EventListener(ApplicationReadyEvent.class)
    public void seedAdmin() {
        if (!enabled) {
            return;
        }

        userRepository.findByUsername(username).orElseGet(() -> {
            User admin = new User(username, passwordEncoder.encode(password), Role.ADMIN);
            return userRepository.save(admin);
        });
    }
}
