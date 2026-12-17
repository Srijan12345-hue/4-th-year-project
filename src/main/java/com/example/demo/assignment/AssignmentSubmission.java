package com.example.demo.assignment;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

/** The work one student did for one assignment. A missing row means the work is not done. */
@Entity
@Table(name = "assignment_submissions",
        uniqueConstraints = @UniqueConstraint(name = "uk_assignment_student",
                columnNames = {"assignment_id", "student_id"}))
@Getter
@Setter
@NoArgsConstructor
public class AssignmentSubmission {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "assignment_id", nullable = false)
    private Long assignmentId;

    @Column(name = "student_id", nullable = false)
    private Long studentId;

    /** DONE only; a missing row means PENDING. */
    @Column(nullable = false, length = 20)
    private String status = "DONE";

    /** What the student wrote or did, if the student added a note. */
    @Column(length = 1000)
    private String note;

    @Column(name = "submitted_at", nullable = false)
    private LocalDateTime submittedAt = LocalDateTime.now();
}
