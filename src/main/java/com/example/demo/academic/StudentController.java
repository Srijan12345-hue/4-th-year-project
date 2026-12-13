package com.example.demo.academic;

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
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/students")
public class StudentController {

    private final AcademicService academicService;
    private final CurrentUser currentUser;

    public StudentController(AcademicService academicService, CurrentUser currentUser) {
        this.academicService = academicService;
        this.currentUser = currentUser;
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN','FACULTY')")
    public List<Student> list(@RequestParam(required = false) Integer semester) {
        return academicService.listStudents(semester);
    }

    /** The record of the signed-in student, for the profile page of the student portal. */
    @GetMapping("/me")
    @PreAuthorize("hasRole('STUDENT')")
    public Student me() {
        return academicService.studentForUser(currentUser.require());
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN','FACULTY')")
    public Student get(@PathVariable Long id) {
        return academicService.getStudent(id);
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Student> create(@RequestBody AcademicService.StudentRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(academicService.createStudent(request));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public Student update(@PathVariable Long id, @RequestBody AcademicService.StudentRequest request) {
        return academicService.updateStudent(id, request);
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        academicService.deleteStudent(id);
        return ResponseEntity.noContent().build();
    }
}
