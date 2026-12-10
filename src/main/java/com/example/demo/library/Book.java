package com.example.demo.library;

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

import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "books")
@Getter
@Setter
@NoArgsConstructor
public class Book {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 20)
    private String isbn;

    @Column(nullable = false, length = 160)
    private String title;

    private String author;

    /** Library branch the book belongs to. */
    @Column(length = 100)
    private String branch;

    /** Academic year the book is meant for. */
    @Column(length = 20)
    private String year;

    /** Semester the book is meant for. */
    @Column(length = 20)
    private String semester;

    /** URL of the book's front cover image. */
    @Column(length = 1000)
    private String coverImageUrl;

    /** Link to the book's copy on Google Drive (or another cloud drive). */
    @Column(length = 1000)
    private String driveLink;

    private Integer availableCopies = 1;

    private Integer totalCopies = 1;

    @Column(length = 80)
    private String department;

    /** Copies on loan right now. Filled by the service; it is not a column in the table. */
    @Transient
    private Integer issuedCopies = 0;

    @Column(name = "issued_to_id")
    private Long issuedToId;

    private LocalDate issueDate;

    private LocalDate dueDate;

    @Column(nullable = false)
    private boolean active = true;

    @Column(nullable = false)
    private LocalDateTime createdAt = LocalDateTime.now();
}