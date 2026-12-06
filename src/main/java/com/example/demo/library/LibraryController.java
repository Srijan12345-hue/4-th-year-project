package com.example.demo.library;

import com.example.demo.security.CurrentUser;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/library")
public class LibraryController {

    private final LibraryService libraryService;
    private final CurrentUser currentUser;

    public LibraryController(LibraryService libraryService, CurrentUser currentUser) {
        this.libraryService = libraryService;
        this.currentUser = currentUser;
    }

    @GetMapping
    public List<Book> search(@RequestParam(required = false) String query) {
        return libraryService.search(query);
    }

    @GetMapping("/{id}")
    public Book get(@PathVariable Long id) {
        return libraryService.getBook(id);
    }

    @GetMapping("/isbn/{isbn}")
    public Book getByIsbn(@PathVariable String isbn) {
        return libraryService.getByIsbn(isbn);
    }

    @PostMapping(value = "/issue", produces = MediaType.APPLICATION_JSON_VALUE)
    @PreAuthorize("hasAnyRole('STUDENT','FACULTY','ADMIN')")
    public ResponseEntity<Issue> issue(@RequestBody LibraryIssueRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(libraryService.issueBook(request.bookId(),
                request.userId(), request.userType(), request.dueDate()));
    }

    @PostMapping("/return/{issueId}")
    @PreAuthorize("hasAnyRole('STUDENT','FACULTY','ADMIN')")
    public ResponseEntity<Issue> returnBook(@PathVariable Long issueId) {
        return ResponseEntity.status(HttpStatus.OK).body(libraryService.returnBook(issueId));
    }

    @GetMapping("/overdue")
    @PreAuthorize("hasAnyRole('STUDENT','FACULTY','ADMIN')")
    public List<Issue> overdue() {
        return libraryService.overdueBooks();
    }

    @GetMapping("/mine")
    @PreAuthorize("hasAnyRole('STUDENT','FACULTY','ADMIN')")
    public List<Issue> mine() {
        return libraryService.userIssues(currentUser.require().getId(),
                currentUser.require().getRole().name());
    }

    public record LibraryIssueRequest(Long bookId, Long userId, String userType, LocalDate dueDate) {
    }

    public record BookRequest(String isbn, String title, String author, Integer totalCopies, String department,
                              String branch, String year, String semester, String coverImageUrl, String driveLink) {
    }

    public record BookUpdateRequest(String title, String author, Integer totalCopies, Integer availableCopies,
                                    String department, String branch, String year, String semester,
                                    String coverImageUrl, String driveLink) {
    }

    @PostMapping(value = "/books", produces = MediaType.APPLICATION_JSON_VALUE)
    @PreAuthorize("hasAnyRole('ADMIN')")
    public ResponseEntity<Book> addBook(@RequestBody BookRequest request) {
        Book book = libraryService.addBook(request.isbn, request.title, request.author,
                request.totalCopies, request.department, request.branch, request.year, request.semester,
                request.coverImageUrl, request.driveLink);
        return ResponseEntity.status(HttpStatus.CREATED).body(book);
    }

    @GetMapping("/books/{id}")
    @PreAuthorize("hasAnyRole('ADMIN')")
    public Book getBook(@PathVariable Long id) {
        return libraryService.getBook(id);
    }

    @DeleteMapping("/books/{id}")
    @PreAuthorize("hasAnyRole('ADMIN')")
    public ResponseEntity<Void> deleteBook(@PathVariable Long id) {
        libraryService.deleteBookById(id);
        return ResponseEntity.ok().build();
    }

    @PutMapping("/books/{id}")
    @PreAuthorize("hasAnyRole('ADMIN')")
    public ResponseEntity<Book> updateBook(@PathVariable Long id, @RequestBody BookUpdateRequest request) {
        Book book = libraryService.updateBook(id, request.title, request.author,
                request.totalCopies, request.availableCopies, request.department, request.branch,
                request.year, request.semester, request.coverImageUrl, request.driveLink);
        return ResponseEntity.ok(book);
    }
}