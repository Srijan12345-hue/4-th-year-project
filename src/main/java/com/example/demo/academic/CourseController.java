package com.example.demo.academic;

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
import java.util.Map;

@RestController
@RequestMapping("/api/courses")
public class CourseController {

    private final AcademicService academicService;

    public CourseController(AcademicService academicService) {
        this.academicService = academicService;
    }

    @GetMapping
    public List<Course> list(@RequestParam(required = false) Integer semester) {
        return academicService.listCourses(semester);
    }

    @GetMapping("/{id}")
    public Course get(@PathVariable Long id) {
        return academicService.getCourse(id);
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN','FACULTY')")
    public ResponseEntity<Course> create(@RequestBody AcademicService.CourseRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(academicService.createCourse(request));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN','FACULTY')")
    public Course update(@PathVariable Long id, @RequestBody AcademicService.CourseRequest request) {
        return academicService.updateCourse(id, request);
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        academicService.deleteCourse(id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/{id}/students")
    @PreAuthorize("hasAnyRole('ADMIN','FACULTY')")
    public List<Student> students(@PathVariable Long id) {
        return academicService.courseStudents(id);
    }

    @PostMapping("/{id}/enroll")
    @PreAuthorize("hasAnyRole('ADMIN','FACULTY')")
    public ResponseEntity<Map<String, Object>> enroll(@PathVariable Long id,
                                                      @RequestBody AcademicService.EnrollmentRequest request) {
        Enrollment enrollment = academicService.enroll(id, request.studentId());
        return ResponseEntity.status(HttpStatus.CREATED).body(Map.of(
                "id", enrollment.getId(),
                "studentId", enrollment.getStudentId(),
                "courseId", enrollment.getCourseId(),
                "enrolledAt", enrollment.getEnrolledAt()));
    }

    @DeleteMapping("/{id}/enroll/{studentId}")
    @PreAuthorize("hasAnyRole('ADMIN','FACULTY')")
    public ResponseEntity<Void> unenroll(@PathVariable Long id, @PathVariable Long studentId) {
        academicService.unenroll(id, studentId);
        return ResponseEntity.noContent().build();
    }
}
