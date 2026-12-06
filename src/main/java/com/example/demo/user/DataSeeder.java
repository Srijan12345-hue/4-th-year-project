package com.example.demo.user;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import jakarta.annotation.PostConstruct;

@Component
public class DataSeeder implements ApplicationRunner {

    private final UserRepository users;
    private final PasswordEncoder passwordEncoder;
    private final String defaultPassword;

    public DataSeeder(UserRepository users,
                      PasswordEncoder passwordEncoder,
                      @Value("${app.seed.default-password}") String defaultPassword) {
        this.users = users;
        this.passwordEncoder = passwordEncoder;
        if (defaultPassword == null || defaultPassword.isBlank()) {
            throw new IllegalStateException(
                    "SEED_DEFAULT_PASSWORD is empty. Set it in .env (see .env.example) "
                            + "so the seeded users get a usable password.");
        }
        this.defaultPassword = defaultPassword;
    }

    @PostConstruct
    public void init() {
        System.out.println("=== DataSeeder @PostConstruct called ===");
        System.out.println("users.count() = " + users.count());
        // Create all seeded users if not exists
        create("tpo@campus.edu", "Campus TPO", Role.TPO);
        create("admin@campus.edu", "Campus Administrator", Role.ADMIN);
        create("faculty@campus.edu", "Faculty Member", Role.FACULTY);
        create("student@campus.edu", "Student User", Role.STUDENT);
        create("security@campus.edu", "Security Officer", Role.SECURITY);
        create("librarian@campus.edu", "Campus Librarian", Role.LIBRARIAN);
        System.out.println("=== DataSeeder @PostConstruct completed, users.count() = " + users.count() + " ===");
    }

    @Override
    public void run(ApplicationArguments args) {
        System.out.println("=== DataSeeder.ApplicationRunner.run called ===");
    }

    private void create(String email, String fullName, Role role) {
        System.out.println("Creating user: " + email);
        if (users.existsByEmail(email)) {
            System.out.println("User " + email + " already exists, skipping");
            return;
        }
        User user = new User();
        user.setEmail(email);
        user.setFullName(fullName);
        user.setPasswordHash(passwordEncoder.encode(defaultPassword));
        user.setRole(role);
        users.save(user);
        System.out.println("Created user: " + email + " with role " + role);
    }
}