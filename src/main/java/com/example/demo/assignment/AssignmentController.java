package com.example.demo.assignment;

import com.example.demo.security.CurrentUser;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/assignments")
public class AssignmentController {

    private final AssignmentService assignmentService;
    private final CurrentUser currentUser;

    public AssignmentController(AssignmentService assignmentService, CurrentUser currentUser) {
        this.assignmentService = assignmentService;
        this.currentUser = currentUser;
    }

    /** Every assignment of the institution, for the office. */
    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN','FACULTY')")
    public List<AssignmentService.AssignmentView> all() {
        return assignmentService.listAll();
    }

    /** The assignments of the subjects of the signed-in student. */
    @GetMapping("/me")
    @PreAuthorize("hasRole('STUDENT')")
    public List<AssignmentService.MyAssignmentView> mine() {
        return assignmentService.myAssignments(currentUser.require());
    }

    /** Every student in the subject, with the work status. */
    @GetMapping("/{id}/submissions")
    @PreAuthorize("hasAnyRole('ADMIN','FACULTY')")
    public List<AssignmentService.SubmissionView> submissions(@PathVariable Long id) {
        return assignmentService.submissions(id);
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN','FACULTY')")
    public ResponseEntity<AssignmentService.AssignmentView> create(
            @RequestBody AssignmentService.AssignmentRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(assignmentService.create(currentUser.require(), request));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN','FACULTY')")
    public AssignmentService.AssignmentView update(@PathVariable Long id,
                                                   @RequestBody AssignmentService.AssignmentRequest request) {
        return assignmentService.update(id, request);
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN','FACULTY')")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        assignmentService.delete(id);
        return ResponseEntity.noContent().build();
    }

    /** The student marks the assigned work as done. */
    @PostMapping("/{id}/submit")
    @PreAuthorize("hasRole('STUDENT')")
    public AssignmentService.MyAssignmentView submit(@PathVariable Long id,
                                                     @RequestBody(required = false) AssignmentService.SubmitRequest request) {
        return assignmentService.submit(currentUser.require(), id, request);
    }
}
