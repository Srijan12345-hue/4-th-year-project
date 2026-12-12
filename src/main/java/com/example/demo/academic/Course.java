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

    /** True when the course has lab parts (PCA1 + PCA2). A course can have theory parts, lab parts, or both. */
    @Column(name = "is_lab")
    private Boolean lab = Boolean.FALSE;

    /**
     * True when the course has theory parts (CA1 + CA2 + CA3 + WCA). A course can have theory parts,
     * lab parts, or both. Null means the course was created before this column existed: such a
     * course counts as theory when it is not a lab.
     */
    @Column(name = "has_theory")
    private Boolean theory;

    @Column(nullable = false)
    private LocalDateTime createdAt = LocalDateTime.now();
}
