package com.example.demo.user;

import com.example.demo.analytics.AuditLogService;
import com.example.demo.common.ApiException;
import com.example.demo.common.BadRequestException;
import com.example.demo.common.ConflictException;
import com.example.demo.common.ForbiddenException;
import com.example.demo.common.NotFoundException;
import com.example.demo.security.JwtService;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class AuthService {

    private final UserRepository users;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final AuditLogService auditLog;

    public AuthService(UserRepository users, PasswordEncoder passwordEncoder, JwtService jwtService,
                       AuditLogService auditLog) {
        this.users = users;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.auditLog = auditLog;
    }

    @Transactional
    public TokenResponse login(String email, String password, String ipAddress) {
        if (email == null || email.isBlank() || password == null || password.isBlank()) {
            throw new BadRequestException("Email and password are required");
        }
        User user = users.findByEmail(normalize(email))
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "Invalid email or password"));
        if (!user.isActive()) {
            throw new ForbiddenException("This account has been disabled");
        }
        if (!passwordEncoder.matches(password, user.getPasswordHash())) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "Invalid email or password");
        }
        user.setLastLogin(LocalDateTime.now());
        users.save(user);
        auditLog.record(user, "LOGIN", "auth", "Successful login", ipAddress);
        String token = jwtService.generateToken(user.getEmail(), user.getRole().name());
        return new TokenResponse(token, "Bearer", jwtService.getExpirationMinutes(), UserView.from(user));
    }

    @Transactional
    public UserView register(String email, String password, String fullName, Role role) {
        if (email == null || email.isBlank() || password == null || password.length() < 6) {
            throw new BadRequestException("A valid email and a password of at least 6 characters are required");
        }
        if (fullName == null || fullName.isBlank()) {
            throw new BadRequestException("Full name is required");
        }
        String normalized = normalize(email);
        if (users.existsByEmail(normalized)) {
            throw new ConflictException("A user with this email already exists");
        }
        User user = new User();
        user.setEmail(normalized);
        user.setPasswordHash(passwordEncoder.encode(password));
        user.setFullName(fullName.trim());
        user.setRole(role == null ? Role.STUDENT : role);
        return UserView.from(users.save(user));
    }

    @Transactional
    public void changePassword(User user, String currentPassword, String newPassword) {
        if (newPassword == null || newPassword.length() < 6) {
            throw new BadRequestException("The new password must be at least 6 characters");
        }
        if (!passwordEncoder.matches(currentPassword == null ? "" : currentPassword, user.getPasswordHash())) {
            throw new BadRequestException("The current password is incorrect");
        }
        user.setPasswordHash(passwordEncoder.encode(newPassword));
        users.save(user);
        auditLog.record(user, "PASSWORD_CHANGED", "auth", "Password updated", "self-service");
    }

    @Transactional(readOnly = true)
    public List<User> requireRoleRecipients(Role role) {
        return users.findByRole(role);
    }

    @Transactional(readOnly = true)
    public User getById(Long id) {
        return users.findById(id).orElseThrow(() -> new NotFoundException("User " + id + " was not found"));
    }

    public static String normalize(String email) {
        return email.trim().toLowerCase();
    }

    public record TokenResponse(String token, String tokenType, long expiresInMinutes, UserView user) {
    }
}
