package com.example.demo.user;

import java.time.LocalDateTime;

public record UserView(Long id,
                       String email,
                       String fullName,
                       Role role,
                       boolean active,
                       LocalDateTime lastLogin,
                       LocalDateTime createdAt) {

    public static UserView from(User user) {
        return new UserView(user.getId(), user.getEmail(), user.getFullName(), user.getRole(),
                user.isActive(), user.getLastLogin(), user.getCreatedAt());
    }
}
