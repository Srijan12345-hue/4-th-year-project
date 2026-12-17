package com.example.demo.library;

import com.example.demo.common.ApiException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/**
 * Builds the temporary read link of each active loan and opens it again for the
 * reader page. A link only works while the loan is open and the ticket is fresh.
 */
@Service
public class BookAccessService {

    private static final Pattern DRIVE_FILE = Pattern.compile("/file/d/([A-Za-z0-9_-]{10,})");
    private static final Pattern DRIVE_ID = Pattern.compile("[?&]id=([A-Za-z0-9_-]{10,})");
    private static final String DRIVE_PREVIEW = "https://drive.google.com/file/d/%s/preview";
    private static final DateTimeFormatter DAY = DateTimeFormatter.ofPattern("d MMM yyyy");
    static final String READER_PATH = "/reader.html?ticket=";

    private final BookRepository books;
    private final IssueRepository issues;
    private final ReadTicketService tickets;

    public BookAccessService(BookRepository books, IssueRepository issues, ReadTicketService tickets) {
        this.books = books;
        this.issues = issues;
        this.tickets = tickets;
    }

    /** One fresh read link for each book the user has on loan right now. */
    @Transactional(readOnly = true)
    public List<ReadLink> linksFor(Long userId, String userType) {
        Map<Long, Book> byId = books.findAll().stream()
                .collect(Collectors.toMap(Book::getId, Function.identity()));
        return issues.findByIssuedToIdAndIssuedToTypeOrderByIssueDateDesc(userId, userType).stream()
                .filter(issue -> !issue.isReturned())
                .map(issue -> {
                    Book book = byId.get(issue.getBookId());
                    String title = book == null ? null : book.getTitle();
                    int lifetime = (int) tickets.getLifetimeMinutes();
                    if (issue.isPending()) {
                        // No link until the librarian accepts the request.
                        return new ReadLink(issue.getId(), issue.getBookId(), title, null, null,
                                false, false, true, false, lifetime);
                    }
                    if (issue.isRejected()) {
                        // The librarian declined, so the book stays closed.
                        return new ReadLink(issue.getId(), issue.getBookId(), title, null, null,
                                false, false, false, true, lifetime);
                    }
                    if (isLoanOver(issue)) {
                        // The loan period has passed, so the book can no longer be opened.
                        return new ReadLink(issue.getId(), issue.getBookId(), title, null, null,
                                false, true, false, false, lifetime);
                    }
                    boolean online = book != null && previewUrl(book.getDriveLink()) != null;
                    if (!online) {
                        return new ReadLink(issue.getId(), issue.getBookId(), title, null, null,
                                false, false, false, false, lifetime);
                    }
                    ReadTicketService.IssuedReadTicket issued = tickets.create(issue.getId(), userId);
                    return new ReadLink(issue.getId(), issue.getBookId(), book.getTitle(),
                            READER_PATH + issued.ticket(),
                            Instant.ofEpochSecond(issued.expiresAtEpochSecond()).toString(),
                            true, false, false, false, lifetime);
                })
                .toList();
    }

    /** Open a read link. No login is needed: the signed ticket carries the rights. */
    @Transactional(readOnly = true)
    public BookViewer open(String ticket) {
        ReadTicketService.ReadTicket parsed = tickets.parse(ticket);
        Issue issue = issues.findById(parsed.issueId())
                .orElseThrow(() -> new ApiException(HttpStatus.FORBIDDEN, "This read link is not valid."));
        if (!issue.getIssuedToId().equals(parsed.userId())) {
            throw new ApiException(HttpStatus.FORBIDDEN, "This read link is not valid.");
        }
        if (issue.isPending()) {
            throw new ApiException(HttpStatus.FORBIDDEN,
                    "The librarian has not accepted this request yet. You can read the book after the librarian accepts it.");
        }
        if (issue.isRejected()) {
            throw new ApiException(HttpStatus.FORBIDDEN,
                    "The librarian did not accept this loan request. Ask the librarian for the book.");
        }
        if (issue.isReturned()) {
            throw new ApiException(HttpStatus.FORBIDDEN, "This loan is closed. Issue the book again to read it.");
        }
        if (isLoanOver(issue)) {
            throw new ApiException(HttpStatus.FORBIDDEN,
                    "Your loan ended on " + issue.getDueDate().format(DAY)
                            + ". Return the book to the library to borrow it again.");
        }
        Book book = books.findById(issue.getBookId())
                .orElseThrow(() -> new ApiException(HttpStatus.FORBIDDEN, "This book is no longer in the catalogue."));
        String viewerUrl = previewUrl(book.getDriveLink());
        if (viewerUrl == null) {
            throw new ApiException(HttpStatus.NOT_FOUND,
                    "This book has no online copy yet. Ask the librarian to add the Drive link.");
        }
        return new BookViewer(book.getTitle(), book.getAuthor(), book.getIsbn(), book.getBranch(),
                viewerUrl,
                Instant.ofEpochSecond(parsed.expiresAtEpochSecond()).toString(),
                tickets.getLifetimeMinutes());
    }

    /** A loan is over when the due date has passed, even if the book is not back yet. */
    private static boolean isLoanOver(Issue issue) {
        return issue.getDueDate() != null && issue.getDueDate().isBefore(LocalDate.now());
    }

    /** Turn a Drive share link into a viewer link, which shows the file without a download button. */
    static String previewUrl(String driveLink) {
        if (driveLink == null || driveLink.isBlank()) {
            return null;
        }
        Matcher file = DRIVE_FILE.matcher(driveLink);
        if (file.find()) {
            return String.format(DRIVE_PREVIEW, file.group(1));
        }
        Matcher id = DRIVE_ID.matcher(driveLink);
        if (id.find()) {
            return String.format(DRIVE_PREVIEW, id.group(1));
        }
        return null;
    }

    public record ReadLink(Long issueId, Long bookId, String title, String url, String expiresAt,
                           boolean onlineCopy, boolean expired, boolean pending, boolean rejected,
                           long lifetimeMinutes) {
    }

    public record BookViewer(String title, String author, String isbn, String branch, String viewerUrl,
                             String expiresAt, long lifetimeMinutes) {
    }
}
