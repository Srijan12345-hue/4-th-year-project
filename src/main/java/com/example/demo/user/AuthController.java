package com.example.demo.user;

import com.example.demo.common.HttpUtils;
import com.example.demo.security.CurrentUser;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;
    private final CurrentUser currentUser;

    public AuthController(AuthService authService, CurrentUser currentUser) {
        this.authService = authService;
        this.currentUser = currentUser;
    }

    @GetMapping("/health")
    public Map<String, Object> health() {
        return Map.of("status", "UP", "service", "smart-campus-management");
    }

    @PostMapping("/login")
    public AuthService.TokenResponse login(@RequestBody LoginRequest request, HttpServletRequest httpRequest) {
        return authService.login(request.email(), request.password(), HttpUtils.clientIp(httpRequest));
    }

    @GetMapping("/me")
    public UserView me() {
        return UserView.from(currentUser.require());
    }

    @PostMapping("/change-password")
    public ResponseEntity<Map<String, String>> changePassword(@RequestBody ChangePasswordRequest request) {
        authService.changePassword(currentUser.require(), request.currentPassword(), request.newPassword());
        return ResponseEntity.status(HttpStatus.OK).body(Map.of("message", "Password updated"));
    }

    /** Admins create accounts for staff/students; public self-registration is not allowed. */
    @PostMapping("/register")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<UserView> register(@RequestBody RegisterRequest request) {
        UserView created = authService.register(request.email(), request.password(), request.fullName(),
                request.role());
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    public record LoginRequest(String email, String password) {
    }

    public record RegisterRequest(String email, String password, String fullName, Role role) {
    }

    public record ChangePasswordRequest(String currentPassword, String newPassword) {
    }
}
