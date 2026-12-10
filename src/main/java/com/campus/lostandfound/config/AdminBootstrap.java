package com.campus.lostandfound.config;

import com.campus.lostandfound.model.User;
import com.campus.lostandfound.model.UserRole;
import com.campus.lostandfound.repository.UserRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

@Component
public class AdminBootstrap implements CommandLineRunner {
    private final UserRepository users;
    private final PasswordEncoder encoder;

    @Value("${app.admin.initial-roll-number:}")
    private String initialRollNumber;
    @Value("${app.admin.initial-password:}")
    private String initialPassword;

    public AdminBootstrap(UserRepository users, PasswordEncoder encoder) {
        this.users = users;
        this.encoder = encoder;
    }

    @Override
    public void run(String... args) {
        if (initialRollNumber == null || initialRollNumber.isBlank()) return;
        String roll = initialRollNumber.trim().toUpperCase();
        if (!roll.matches("[A-Z0-9]{10}") || initialPassword == null || initialPassword.length() < 12
                || !initialPassword.matches("(?s).*[a-z].*") || !initialPassword.matches("(?s).*[A-Z].*")
                || !initialPassword.matches("(?s).*\\d.*") || !initialPassword.matches("(?s).*[^A-Za-z0-9].*")) {
            throw new IllegalStateException("Initial admin setup requires a 10-character roll number and a password of at least 12 characters.");
        }
        var existing = users.findByRollNumber(roll);
        if (existing.isEmpty()) {
            User admin = new User();
            admin.setRollNumber(roll);
            admin.setPassword(encoder.encode(initialPassword));
            admin.setRole(UserRole.ADMIN);
            users.save(admin);
        } else if (existing.get().getRole() != UserRole.ADMIN) {
            throw new IllegalStateException("Initial admin roll number already belongs to a non-admin account.");
        }
    }
}
