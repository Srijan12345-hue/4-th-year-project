package com.example.demo.library;

import com.example.demo.analytics.AuditLogService;
import com.example.demo.common.BadRequestException;
import com.example.demo.common.NotFoundException;
import com.example.demo.common.ConflictException;
import com.example.demo.user.Role;
import com.example.demo.user.User;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Service
public class LibraryService {

    private final BookRepository books;
    private final IssueRepository issues;
    private final AuditLogService auditLog;

    public LibraryService(BookRepository books, IssueRepository issues, AuditLogService auditLog) {
        this.books = books;
        this.issues = issues;
        this.auditLog = auditLog;
    }

    /** Search books by title, author or ISBN. */
    @Transactional(readOnly = true)
    public List<Book> search(String query) {
        if (query == null || query.isBlank()) {
            return books.findAll();
        }
        String q = query.trim().toLowerCase();
        return books.findAll().stream()
                .filter(b -> matches(b.getTitle(), q) || matches(b.getAuthor(), q) || matches(b.getIsbn(), q)
                        || matches(b.getBranch(), q) || matches(b.getDepartment(), q)
                        || matches(b.getYear(), q) || matches(b.getSemester(), q))
                .toList();
    }

    private static boolean matches(String value, String query) {
        return value != null && value.toLowerCase().contains(query);
    }

    @Transactional(readOnly = true)
    public Book getBook(Long id) {
        return books.findById(id).orElseThrow(() -> new NotFoundException("Book " + id + " was not found"));
    }

    @Transactional(readOnly = true)
    public Book getByIsbn(String isbn) {
        return books.findByIsbn(isbn).orElseThrow(() -> new NotFoundException("Book with ISBN " + isbn + " was not found"));
    }

    /** Issue a book to a user. Only one active issue per book allowed. */
    @Transactional
    public Issue issueBook(Long bookId, Long userId, String userType, LocalDate dueDate) {
        if (dueDate == null || dueDate.isBefore(LocalDate.now())) {
            throw new BadRequestException("Due date must be in the future");
        }
        Book book = getBook(bookId);
        if (!book.isActive() || book.getAvailableCopies() <= 0) {
            throw new ConflictException("This book is currently unavailable");
        }
        if (issues.findByBookIdAndReturnedOrderByIssueDateDesc(bookId, false).stream().anyMatch(i -> !i.isReturned())) {
            throw new ConflictException("An active issue already exists for this book");
        }
        Issue issue = new Issue();
        issue.setBookId(bookId);
        issue.setIssuedToId(userId);
        issue.setIssuedToType(userType);
        issue.setDueDate(dueDate);
        issue.setIssueDate(LocalDate.now());
        Issue saved = issues.save(issue);
        book.setAvailableCopies(book.getAvailableCopies() - 1);
        books.save(book);
        auditLog.record(userId != null ? null : User.class.cast(null), "BOOK_ISSUED", "library",
                "Book ISBN " + book.getIsbn() + " issued to " + userType, "internal");
        return saved;
    }

    /** Mark a book as returned and update availability. */
    @Transactional
    public Issue returnBook(Long issueId, Long userId) {
        Issue issue = issues.findById(issueId).orElseThrow(() -> new NotFoundException("Issue " + issueId + " was not found"));
        if (issue.isReturned()) {
            throw new ConflictException("This issue has already been recorded as returned");
        }
        issue.setReturned(true);
        issue.setReturnDate(LocalDate.now());
        Issue saved = issues.save(issue);
        Book book = books.getReferenceById(issue.getBookId());
        book.setAvailableCopies(book.getAvailableCopies() + 1);
        books.save(book);
        auditLog.record(userId != null ? null : User.class.cast(null), "BOOK_RETURNED", "library",
                "Book ISBN " + book.getIsbn() + " returned", "internal");
        return saved;
    }

    /** Check for overdue books. Returns all issues past their due date and not yet returned. */
    @Transactional(readOnly = true)
    public List<Issue> overdueBooks() {
        return issues.findByReturnedFalseOrderByIssueDateDesc().stream()
                .filter(i -> i.getDueDate() != null && i.getDueDate().isBefore(LocalDate.now()))
                .toList();
    }

    /** List all active (not yet returned) issues for a user. */
    @Transactional(readOnly = true)
    public List<Issue> userIssues(Long userId, String userType) {
        return issues.findByIssuedToIdAndIssuedToTypeOrderByIssueDateDesc(userId, userType);
    }

    /** Borrow a book for a user. */
    @Transactional
    public Issue borrowBook(Long bookId, Long userId, String userType, LocalDate dueDate) {
        Book book = getBook(bookId);
        if (!book.isActive() || book.getAvailableCopies() <= 0) {
            throw new ConflictException("This book is currently unavailable");
        }
        // Check if user already has an active issue for this book
        if (issues.findByBookIdAndReturnedOrderByIssueDateDesc(bookId, false).stream().anyMatch(i -> !i.isReturned() && i.getIssuedToId().equals(userId) && i.getIssuedToType().equals(userType))) {
            throw new ConflictException("You already have an active issue for this book");
        }
        Issue issue = new Issue();
        issue.setBookId(bookId);
        issue.setIssuedToId(userId);
        issue.setIssuedToType(userType);
        issue.setDueDate(dueDate);
        issue.setIssueDate(LocalDate.now());
        Issue saved = issues.save(issue);
        book.setAvailableCopies(book.getAvailableCopies() - 1);
        books.save(book);
        auditLog.record(userId != null ? null : User.class.cast(null), "BOOK_ISSUED", "library",
                "Book ISBN " + book.getIsbn() + " issued to " + userType, "internal");
        return saved;
    }

    /** Return a borrowed book. */
    @Transactional
    public Issue returnBookIssue(Long issueId, Long userId) {
        Issue issue = issues.findById(issueId).orElseThrow(() -> new NotFoundException("Issue " + issueId + " was not found"));
        if (issue.isReturned()) {
            throw new ConflictException("This issue has already been recorded as returned");
        }
        issue.setReturned(true);
        issue.setReturnDate(LocalDate.now());
        Issue saved = issues.save(issue);
        Book book = books.getReferenceById(issue.getBookId());
        book.setAvailableCopies(book.getAvailableCopies() + 1);
        books.save(book);
        auditLog.record(userId != null ? null : User.class.cast(null), "BOOK_RETURNED", "library",
                "Book ISBN " + book.getIsbn() + " returned", "internal");
        return saved;
    }

    /** Add a new book (admin only) */
    @Transactional
    public Book addBook(String isbn, String title, String author, Integer totalCopies, String department,
                        String branch, String year, String semester, String coverImageUrl, String driveLink) {
        if (title == null || title.isBlank()) {
            throw new BadRequestException("Book name is required");
        }
        // The add form only asks for branch, name, front page link and drive link,
        // so an internal ISBN is generated when the caller does not supply one.
        String normalizedIsbn = isbn == null || isbn.isBlank()
                ? "AUTO-" + System.currentTimeMillis()
                : isbn.trim();
        if (books.findByIsbn(normalizedIsbn).isPresent()) {
            throw new ConflictException("A book with ISBN " + normalizedIsbn + " already exists");
        }
        Book book = new Book();
        book.setIsbn(normalizedIsbn);
        book.setTitle(title.trim());
        book.setAuthor(author);
        book.setBranch(branch);
        book.setYear(year);
        book.setSemester(semester);
        book.setTotalCopies(totalCopies != null ? totalCopies : 1);
        book.setAvailableCopies(totalCopies != null ? totalCopies : 1);
        book.setDepartment(department);
        book.setCoverImageUrl(coverImageUrl);
        book.setDriveLink(driveLink);
        book.setActive(true);
        return books.save(book);
    }

    /** Delete a book by ID (admin only) */
    @Transactional
    public void deleteBookById(Long id) {
        books.delete(getBook(id));
    }

    /** Update a book (admin only) */
    @Transactional
    public Book updateBook(Long id, String title, String author, Integer totalCopies, Integer availableCopies,
                           String department, String branch, String year, String semester,
                           String coverImageUrl, String driveLink) {
        Book book = getBook(id);
        if (title != null) book.setTitle(title);
        if (author != null) book.setAuthor(author);
        if (branch != null) book.setBranch(branch);
        if (year != null) book.setYear(year);
        if (semester != null) book.setSemester(semester);
        if (totalCopies != null) {
            book.setTotalCopies(totalCopies);
            book.setAvailableCopies(availableCopies != null ? availableCopies : totalCopies);
        }
        if (department != null) book.setDepartment(department);
        if (coverImageUrl != null) book.setCoverImageUrl(coverImageUrl);
        if (driveLink != null) book.setDriveLink(driveLink);
        return books.save(book);
    }
}

