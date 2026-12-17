package com.example.demo.notice;

import com.example.demo.user.Role;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.stream.Collectors;

@Entity
@Table(name = "notices")
@Getter
@Setter
@NoArgsConstructor
public class Notice {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 200)
    private String title;

    @Column(nullable = false, length = 4000)
    private String body;

    /** Comma separated role names; empty means "everyone". */
    @Column(name = "issued_for_roles", length = 200)
    private String issuedForRoles;

    private LocalDate validFrom;

    private LocalDate validTo;

    private Long createdById;

    @Column(length = 120)
    private String createdByName;

    @Column(nullable = false)
    private LocalDateTime createdAt = LocalDateTime.now();

    public Set<Role> roles() {
        if (issuedForRoles == null || issuedForRoles.isBlank()) {
            return Set.of();
        }
        return Arrays.stream(issuedForRoles.split(","))
                .map(String::trim)
                .filter(token -> !token.isEmpty())
                .map(token -> {
                    for (Role role : Role.values()) {
                        if (role.name().equalsIgnoreCase(token)) {
                            return role;
                        }
                    }
                    return null;
                })
                .filter(role -> role != null)
                .collect(Collectors.toCollection(LinkedHashSet::new));
    }

    public void setRoles(Collection<Role> roles) {
        this.issuedForRoles = roles == null || roles.isEmpty()
                ? ""
                : roles.stream().distinct().map(Enum::name).collect(Collectors.joining(","));
    }
}
