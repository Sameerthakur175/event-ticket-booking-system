package com.incubyte.ticketbooking.config;


import com.incubyte.ticketbooking.Enum.Role;
import com.incubyte.ticketbooking.entity.User;
import com.incubyte.ticketbooking.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.util.Locale;

@Component
@RequiredArgsConstructor
public class AdminInitializer implements CommandLineRunner {


    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    @Value("${admin.email}")
    private String adminEmail;

    @Value("${admin.password}")
    private String adminPassword;

    @Override
    public void run(String... args) {

        String email = adminEmail.trim()
                .toLowerCase(Locale.ROOT);

        if (adminPassword.isBlank()
                || adminPassword.length() < 8
                || adminPassword.getBytes(
                StandardCharsets.UTF_8
        ).length > 72) {

            throw new IllegalStateException(
                    "Invalid admin password"
            );
        }

        var existing = userRepository.findByEmail(email);

        if (existing.isPresent()) {

            if (existing.get().getRole() != Role.ADMIN) {
                throw new IllegalStateException(
                        "Admin email belongs to a regular user"
                );
            }

            return;
        }

        User admin = User.builder()
                .email(email)
                .password(
                        passwordEncoder.encode(adminPassword)
                )
                .role(Role.ADMIN)
                .build();

        userRepository.save(admin);
    }

}
