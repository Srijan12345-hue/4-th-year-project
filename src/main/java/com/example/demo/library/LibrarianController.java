package com.example.demo.library;

import com.example.demo.user.Role;
import com.example.demo.user.UserRepository;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** Librarian tab: librarians are staff accounts (users with {@link Role#LIBRARIAN}). */
@RestController
@RequestMapping("/api/librarians")
public class LibrarianController {

    private final UserRepository users;

    public LibrarianController(UserRepository users) {
        this.users = users;
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN','LIBRARIAN')")
    public List<LibrarianView> list() {
        return users.findByRole(Role.LIBRARIAN).stream()
                .map(user -> new LibrarianView(user.getId(), user.getFullName(), user.getEmail()))
                .toList();
    }

    public record LibrarianView(Long id, String name, String email) {
    }
}
