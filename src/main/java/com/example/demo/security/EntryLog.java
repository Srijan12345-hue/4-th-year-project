package com.example.demo.security;

import com.example.demo.user.User;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

@Entity
@Table(name = "entry_logs")
@Getter
@Setter
@NoArgsConstructor
public class EntryLog {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "user_id")
    private Long userId;

    @Column(name = "user_email", length = 160)
    private String userEmail;

    @Column(name = "user_role", length = 20)
    private String userRole;

    @Column(name = "action", nullable = false, length = 50)
    private String action; // "CHECK_IN", "CHECK_OUT"

    @Column(name = "gate", length = 50)
    private String gate;

    @Column(name = "purpose", length = 200)
    private String purpose;

    @Column(nullable = false)
    private LocalDateTime timestamp = LocalDateTime.now();

    @Column(length = 200)
    private String ipAddress;
}