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
@Table(name = "courses")
@Getter
@Setter
@NoArgsConstructor
public class Course {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 20)
    private String code;

    @Column(nullable = false, length = 160)
    private String name;

    private Long facultyId;

    @Column(nullable = false)
    private Integer semester = 1;

    @Column(nullable = false)
    private Integer credits = 3;

    @Column(length = 120)
    private String department;

    /** True for a lab course (PCA1 + PCA2), false for a theory course (CA1 + CA2 + CA3 + WCA). */
    @Column(name = "is_lab")
    private Boolean lab = Boolean.FALSE;

    @Column(nullable = false)
    private LocalDateTime createdAt = LocalDateTime.now();
}
