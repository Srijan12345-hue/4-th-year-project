package com.example.demo.exam;

import com.example.demo.academic.AcademicService;
import com.example.demo.academic.Student;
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
@RequestMapping("/api/exams")
public class ExamController {

    private final ExamService examService;
    private final AcademicService academicService;
    private final CurrentUser currentUser;

    public ExamController(ExamService examService, AcademicService academicService, CurrentUser currentUser) {
        this.examService = examService;
        this.academicService = academicService;
        this.currentUser = currentUser;
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN','FACULTY','TPO')")
    public List<ExamView> list() {
        return examService.all();
    }

    /** The examination timetable of the signed-in student. */
    @GetMapping("/me")
    @PreAuthorize("hasRole('STUDENT')")
    public List<ExamView> mine() {
        Student student = academicService.studentForUser(currentUser.require());
        return examService.forClass(student.getSection(), student.getYear());
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN','FACULTY','TPO')")
    public ExamView get(@PathVariable Long id) {
        return examService.get(id);
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ExamView> create(@RequestBody ExamService.ExamRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(examService.create(request, currentUser.require()));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ExamView update(@PathVariable Long id, @RequestBody ExamService.ExamRequest request) {
        return examService.update(id, request, currentUser.require());
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        examService.delete(id, currentUser.require());
        return ResponseEntity.noContent().build();
    }
}
