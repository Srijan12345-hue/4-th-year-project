package com.example.demo.feedback;

import com.example.demo.security.CurrentUser;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/feedback")
public class FeedbackController {

    private final FeedbackService feedbackService;
    private final CurrentUser currentUser;

    public FeedbackController(FeedbackService feedbackService, CurrentUser currentUser) {
        this.feedbackService = feedbackService;
        this.currentUser = currentUser;
    }

    /** Every entry, for the office. */
    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN','FACULTY')")
    public List<FeedbackService.FeedbackView> all() {
        return feedbackService.listAll();
    }

    @GetMapping("/summary")
    @PreAuthorize("hasAnyRole('ADMIN','FACULTY')")
    public FeedbackService.SummaryView summary() {
        return feedbackService.summary();
    }

    /** The entries of the signed-in student. */
    @GetMapping("/me")
    @PreAuthorize("hasRole('STUDENT')")
    public List<FeedbackService.FeedbackView> mine() {
        return feedbackService.myFeedback(currentUser.require());
    }

    @PostMapping
    @PreAuthorize("hasRole('STUDENT')")
    public ResponseEntity<FeedbackService.FeedbackView> submit(
            @RequestBody FeedbackService.FeedbackRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(feedbackService.submit(currentUser.require(), request));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('STUDENT','ADMIN')")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        feedbackService.delete(currentUser.require(), id);
        return ResponseEntity.noContent().build();
    }
}
