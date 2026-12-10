package com.example.demo.library;

import com.example.demo.analytics.AuditLogService;
import com.example.demo.common.BadRequestException;
import com.example.demo.common.NotFoundException;
import com.example.demo.common.ConflictException;
import com.example.demo.user.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

@Service
public class LibraryService {

    private static final int LOAN_DAYS = 14;

    private final BookRepository books;
    private final IssueRepository issues;
    private final AuditLogService auditLog;
    private final UserRepository users;

    public LibraryService(BookRepository books, IssueRepository issues, AuditLogService auditLog,
                          UserRepository users) {
        this.books = books;
        this.issues = issues;
        this.auditLog = auditLog;
        this.users = users;
    }

    /** Search books by title, author or ISBN. */
    @Transactional(readOnly = true)
    public List<Book> search(String query) {
        if (query == null || query.isBlank()) {
            return withIssuedCopies(books.findAll());
        }
        String q = query.trim().toLowerCase();
        return withIssuedCopies(books.findAll().stream()
                .filter(b -> matches(b.getTitle(), q) || matches(b.getAuthor(), q) || matches(b.getIsbn(), q)
                        || matches(b.getBranch(), q) || matches(b.getDepartment(), q)
                        || matches(b.getYear(), q) || matches(b.getSemester(), q))
                .toList());
    }

    /**
     * Count the copies that are out on loan right now and put the number on each book.
     * This count comes from the loan rows, so it stays correct even when the copy
     * numbers of an old book do not match.
     */
    private List<Book> withIssuedCopies(List<Book> list) {
        for (Book book : list) {
            long onLoan = issues.findByBookIdAndReturnedOrderByIssueDateDesc(book.getId(), false).stream()
                    .filter(Issue::isOnLoan)
                    .count();
            book.setIssuedCopies((int) onLoan);
        }
        return list;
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

    /**
     * A student asks for a book. The loan starts only when the librarian accepts it,
     * so the request waits as PENDING until then.
     */
    @Transactional
    public Issue requestBook(Long bookId, Long userId, String userType, LocalDate dueDate) {
        return createIssue(bookId, userId, userType, dueDate, false);
    }

    /** The librarian or the admin hands the book out directly, without a request. */
    @Transactional
    public Issue issueBook(Long bookId, Long userId, String userType, LocalDate dueDate) {
        return createIssue(bookId, userId, userType, dueDate, true);
    }

    /** Issue a book to a user. Only one approved loan per book allowed. */
    private Issue createIssue(Long bookId, Long userId, String userType, LocalDate dueDate, boolean approveNow) {
        if (dueDate == null || dueDate.isBefore(LocalDate.now())) {
            throw new BadRequestException("Due date must be in the future");
        }
        Book book = getBook(bookId);
        if (!book.isActive() || book.getAvailableCopies() <= 0) {
            throw new ConflictException("This book is currently unavailable");
        }
        if (issues.findByBookIdAndReturnedOrderByIssueDateDesc(bookId, false).stream()
                .anyMatch(Issue::isOnLoan)) {
            throw new ConflictException("An active issue already exists for this book");
        }
        boolean alreadyAsked = issues.findByIssuedToIdAndIssuedToTypeOrderByIssueDateDesc(userId, userType)
                .stream()
                .anyMatch(i -> bookId.equals(i.getBookId()) && i.isPending());
        if (alreadyAsked) {
            throw new ConflictException("You already asked for this book. The librarian has not answered yet");
        }
        Issue issue = new Issue();
        issue.setBookId(bookId);
        issue.setIssuedToId(userId);
        issue.setIssuedToType(userType);
        issue.setDueDate(dueDate);
        issue.setIssueDate(LocalDate.now());
        issue.setStatus(approveNow ? Issue.APPROVED : Issue.PENDING);
        Issue saved = issues.save(issue);
        if (!approveNow) {
            auditLog.record(null, "BOOK_REQUESTED", "library",
                    "Book ISBN " + book.getIsbn() + " requested by " + userType, "internal");
            return saved;
        }
        book.setAvailableCopies(book.getAvailableCopies() - 1);
        books.save(book);
        auditLog.record(null, "BOOK_ISSUED", "library",
                "Book ISBN " + book.getIsbn() + " issued to " + userType, "internal");
        return saved;
    }

    /** The requests that wait for the librarian. */
    @Transactional(readOnly = true)
    public List<LoanRequest> pendingRequests() {
        return issues.findByStatusOrderByIssueDateDesc(Issue.PENDING).stream()
                .map(issue -> new LoanRequest(issue.getId(), issue.getBookId(),
                        books.findById(issue.getBookId()).map(Book::getTitle).orElse(null),
                        issue.getIssuedToId(), requesterName(issue.getIssuedToId()),
                        issue.getIssuedToType(), issue.getIssueDate(), issue.getDueDate()))
                .toList();
    }

    private String requesterName(Long userId) {
        return users.findById(userId)
                .map(u -> u.getFullName() == null || u.getFullName().isBlank() ? u.getEmail() : u.getFullName())
                .orElse("User #" + userId);
    }

    /** The librarian accepts a request. The loan then starts and the book can be read. */
    @Transactional
    public Issue approveRequest(Long issueId) {
        Issue issue = getPending(issueId);
        Book book = getBook(issue.getBookId());
        if (!book.isActive() || book.getAvailableCopies() <= 0) {
            throw new ConflictException("No copy of this book is free right now. Decline the request instead");
        }
        issue.setStatus(Issue.APPROVED);
        issue.setIssueDate(LocalDate.now());
        issue.setDueDate(LocalDate.now().plusDays(LOAN_DAYS));
        Issue saved = issues.save(issue);
        book.setAvailableCopies(book.getAvailableCopies() - 1);
        books.save(book);
        auditLog.record(null, "BOOK_ISSUED", "library",
                "Book ISBN " + book.getIsbn() + " issued to " + issue.getIssuedToType(), "internal");
        return saved;
    }

    /** The librarian declines a request. The student then gets no read link. */
    @Transactional
    public Issue rejectRequest(Long issueId) {
        Issue issue = getPending(issueId);
        issue.setStatus(Issue.REJECTED);
        issue.setReturnDate(LocalDate.now());
        Issue saved = issues.save(issue);
        auditLog.record(null, "BOOK_REQUEST_DECLINED", "library",
                "Book request " + issueId + " declined by the librarian", "internal");
        return saved;
    }

    private Issue getPending(Long issueId) {
        Issue issue = issues.findById(issueId)
                .orElseThrow(() -> new NotFoundException("Issue " + issueId + " was not found"));
        if (!issue.isPending()) {
            throw new ConflictException("This request was already handled");
        }
        return issue;
    }

    /** Mark a book as returned and update availability. */
    @Transactional
    public Issue returnBook(Long issueId) {
        Issue issue = issues.findById(issueId).orElseThrow(() -> new NotFoundException("Issue " + issueId + " was not found"));
        if (issue.isReturned()) {
            throw new ConflictException("This issue has already been recorded as returned");
        }
        if (issue.isPending()) {
            throw new ConflictException("The librarian has not accepted this request yet");
        }
        if (issue.isRejected()) {
            throw new ConflictException("The librarian declined this request");
        }
        issue.setReturned(true);
        issue.setReturnDate(LocalDate.now());
        Issue saved = issues.save(issue);
        Book book = books.getReferenceById(issue.getBookId());
        book.setAvailableCopies(book.getAvailableCopies() + 1);
        books.save(book);
        auditLog.record(null, "BOOK_RETURNED", "library",
                "Book ISBN " + book.getIsbn() + " returned", "internal");
        return saved;
    }

    /** Check for overdue books. Returns all issues past their due date and not yet returned. */
    @Transactional(readOnly = true)
    public List<Issue> overdueBooks() {
        return issues.findByReturnedFalseOrderByIssueDateDesc().stream()
                .filter(Issue::isOnLoan)
                .filter(i -> i.getDueDate() != null && i.getDueDate().isBefore(LocalDate.now()))
                .toList();
    }

    /** One request as the librarian sees it. */
    public record LoanRequest(Long issueId, Long bookId, String bookTitle, Long requesterId, String requesterName,
                              String requesterType, LocalDate requestedOn, LocalDate wantedDueDate) {
    }

    /** List all active (not yet returned) issues for a user. */
    @Transactional(readOnly = true)
    public List<Issue> userIssues(Long userId, String userType) {
        return issues.findByIssuedToIdAndIssuedToTypeOrderByIssueDateDesc(userId, userType);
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

