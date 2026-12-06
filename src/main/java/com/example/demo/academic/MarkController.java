package com.example.demo.academic;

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
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/marks")
public class MarkController {

    private final AcademicService academicService;
    private final CurrentUser currentUser;

    public MarkController(AcademicService academicService, CurrentUser currentUser) {
        this.academicService = academicService;
        this.currentUser = currentUser;
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN','FACULTY')")
    public List<Mark> list(@RequestParam(required = false) Long studentId,
                           @RequestParam(required = false) Long courseId) {
        return academicService.listMarks(studentId, courseId);
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN','FACULTY')")
    public ResponseEntity<Mark> add(@RequestBody AcademicService.MarkRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(academicService.addMark(request, currentUser.require()));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN','FACULTY')")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        academicService.deleteMark(id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/me")
    @PreAuthorize("hasRole('STUDENT')")
    public List<Mark> mine(@RequestParam(required = false) Long courseId) {
        Student student = academicService.studentForUser(currentUser.require());
        return academicService.listMarks(student.getId(), courseId);
    }
}
