package com.example.demo.academic;

import com.example.demo.security.CurrentUser;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/attendance")
public class AttendanceController {

    private final AcademicService academicService;
    private final CurrentUser currentUser;

    public AttendanceController(AcademicService academicService, CurrentUser currentUser) {
        this.academicService = academicService;
        this.currentUser = currentUser;
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN','FACULTY')")
    public List<Attendance> mark(@RequestBody List<AcademicService.AttendanceEntry> entries) {
        return academicService.markAttendance(entries, currentUser.require());
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN','FACULTY')")
    public List<Attendance> list(@RequestParam(required = false) Long studentId,
                                 @RequestParam(required = false) Long courseId,
                                 @RequestParam(required = false) LocalDate from,
                                 @RequestParam(required = false) LocalDate to) {
        return academicService.attendanceRecords(studentId, courseId, from, to);
    }

    @GetMapping("/summary/{studentId}")
    @PreAuthorize("hasAnyRole('ADMIN','FACULTY')")
    public StudentReport.AttendanceSummary summary(@PathVariable Long studentId,
                                                   @RequestParam(required = false) Long courseId) {
        return academicService.attendanceSummary(studentId, courseId);
    }

    /** Students can check their own attendance percentage. */
    @GetMapping("/me")
    @PreAuthorize("hasRole('STUDENT')")
    public StudentReport.AttendanceSummary mine(@RequestParam(required = false) Long courseId) {
        Student student = academicService.studentForUser(currentUser.require());
        return academicService.attendanceSummary(student.getId(), courseId);
    }
}
