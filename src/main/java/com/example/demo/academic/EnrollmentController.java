package com.example.demo.academic;

import com.example.demo.security.CurrentUser;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** Read-only list of enrollments, so the admin can see which student takes which subject. */
@RestController
@RequestMapping("/api/enrollments")
public class EnrollmentController {

    private final AcademicService academicService;
    private final CurrentUser currentUser;

    public EnrollmentController(AcademicService academicService, CurrentUser currentUser) {
        this.academicService = academicService;
        this.currentUser = currentUser;
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN','FACULTY')")
    public List<AcademicService.EnrollmentView> list() {
        return academicService.listEnrollments();
    }

    /** The subjects of the signed-in student. */
    @GetMapping("/me")
    @PreAuthorize("hasRole('STUDENT')")
    public List<AcademicService.EnrollmentView> mine() {
        Student student = academicService.studentForUser(currentUser.require());
        return academicService.listEnrollmentsForStudent(student.getId());
    }
}
