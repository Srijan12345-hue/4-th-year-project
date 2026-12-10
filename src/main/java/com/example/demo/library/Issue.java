package com.example.demo.library;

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

@Entity
@Table(name = "issues")
@Getter
@Setter
@NoArgsConstructor
public class Issue {

    /** The student asked for the book and waits for the librarian. */
    public static final String PENDING = "PENDING";
    /** The librarian accepted the loan. */
    public static final String APPROVED = "APPROVED";
    /** The librarian declined the request, so the book cannot be read. */
    public static final String REJECTED = "REJECTED";

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "book_id", nullable = false)
    private Long bookId;

    @Column(name = "issued_to_id", nullable = false)
    private Long issuedToId;

    @Column(name = "issued_to_type", nullable = false, length = 20)
    private String issuedToType; // "STUDENT", "FACULTY", "ADMIN"

    @Column(nullable = false)
    private LocalDate issueDate = LocalDate.now();

    @Column
    private LocalDate dueDate;

    @Column
    private LocalDate returnDate;

    @Column(nullable = false)
    private boolean overdue = false;

    @Column(nullable = false)
    private boolean returned = false;

    /** PENDING, APPROVED or REJECTED. Old rows without a value count as approved. */
    @Column(length = 20)
    private String status = APPROVED;

    public boolean isPending() {
        return PENDING.equals(status);
    }

    public boolean isRejected() {
        return REJECTED.equals(status);
    }

    /** An approved loan that is still running. */
    public boolean isOnLoan() {
        return !isPending() && !isRejected() && !returned;
    }
}