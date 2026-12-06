package com.example.demo.user;

import com.example.demo.common.BadRequestException;
import com.example.demo.common.NotFoundException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class UserService {

    private final UserRepository users;
    private final PasswordEncoder passwordEncoder;

    public UserService(UserRepository users, PasswordEncoder passwordEncoder) {
        this.users = users;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional(readOnly = true)
    public List<UserView> list(Role role) {
        List<User> found = role == null ? users.findAll() : users.findByRole(role);
        return found.stream().map(UserView::from).toList();
    }

    @Transactional(readOnly = true)
    public UserView get(Long id) {
        return UserView.from(find(id));
    }

    @Transactional
    public UserView changeRole(Long id, Role role) {
        if (role == null) {
            throw new BadRequestException("A role is required");
        }
        User user = find(id);
        user.setRole(role);
        return UserView.from(users.save(user));
    }

    @Transactional
    public UserView setActive(Long id, boolean active) {
        User user = find(id);
        user.setActive(active);
        return UserView.from(users.save(user));
    }

    @Transactional
    public void resetPassword(Long id, String newPassword) {
        if (newPassword == null || newPassword.length() < 6) {
            throw new BadRequestException("The new password must be at least 6 characters");
        }
        User user = find(id);
        user.setPasswordHash(passwordEncoder.encode(newPassword));
        users.save(user);
    }

    @Transactional
    public void delete(Long id) {
        User user = find(id);
        users.delete(user);
    }

    private User find(Long id) {
        return users.findById(id).orElseThrow(() -> new NotFoundException("User " + id + " was not found"));
    }
}
