package com.example.demo.academic;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Transient;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "faculty")
@Getter
@Setter
@NoArgsConstructor
public class Faculty {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 30)
    private String empId;

    @Column(nullable = false, length = 120)
    private String fullName;

    private Long userId;

    @Column(length = 120)
    private String department;

    @Column(length = 80)
    private String designation;

    /** Sign-in email of the linked FACULTY account. Filled by the service; not a column. */
    @Transient
    private String email;
}
