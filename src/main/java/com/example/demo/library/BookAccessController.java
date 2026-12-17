package com.example.demo.library;

import com.example.demo.security.CurrentUser;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/library")
public class BookAccessController {

    private final BookAccessService bookAccess;
    private final CurrentUser currentUser;

    public BookAccessController(BookAccessService bookAccess, CurrentUser currentUser) {
        this.bookAccess = bookAccess;
        this.currentUser = currentUser;
    }

    /** The links are made automatically for every book the signed-in user has on loan. */
    @GetMapping("/read-links")
    @PreAuthorize("hasAnyRole('STUDENT','FACULTY','ADMIN')")
    public List<BookAccessService.ReadLink> readLinks() {
        var user = currentUser.require();
        return bookAccess.linksFor(user.getId(), user.getRole().name());
    }

    /** Opened by reader.html. The ticket is the credential, so no login is needed. */
    @GetMapping("/read/{ticket}")
    public ResponseEntity<BookAccessService.BookViewer> open(@PathVariable String ticket) {
        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .body(bookAccess.open(ticket));
    }
}
