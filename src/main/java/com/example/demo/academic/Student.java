package com.example.demo.academic;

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
@Table(name = "students")
@Getter
@Setter
@NoArgsConstructor
public class Student {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 30)
    private String rollNo;

    @Column(nullable = false, length = 120)
    private String fullName;

    @Column(length = 160)
    private String email;

    private Long userId;

    private Long courseId;

    @Column(nullable = false)
    private Integer semester = 1;

    @Column(length = 120)
    private String department;

    @Column(nullable = false)
    private LocalDateTime createdAt = LocalDateTime.now();
}
