package com.pilatesdluxe.config;

import com.pilatesdluxe.user.Role;
import com.pilatesdluxe.user.User;
import com.pilatesdluxe.user.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.password.PasswordEncoder;

// CHANGE: bootstrap ADMIN account created at startup from env (ADMIN_EMAIL / ADMIN_PASSWORD) - no credentials hardcoded in code
@Configuration
@RequiredArgsConstructor
@Slf4j
public class AdminInitializer {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final AppProperties appProperties;

    @Bean
    public ApplicationRunner bootstrapAdmin() {
        return args -> {
            String email = appProperties.admin().email();
            if (!userRepository.existsByEmailIgnoreCase(email)) {
                User admin = User.builder()
                        .name("Studio Admin")
                        .email(email)
                        .passwordHash(passwordEncoder.encode(appProperties.admin().password()))
                        .role(Role.ADMIN)
                        .build();
                userRepository.save(admin);
                log.info("Bootstrap admin created for {}", email);
            }
        };
    }
}
