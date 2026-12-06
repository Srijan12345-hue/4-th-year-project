package com.example.demo.academic;

import com.example.demo.security.CurrentUser;
import com.example.demo.common.NotFoundException;
import com.example.demo.user.Role;
import com.example.demo.user.User;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Semester-wise performance and attendance reports, as JSON and as PDF (report section 5.2). */
@RestController
@RequestMapping("/api/students")
public class ReportController {

    private final AcademicService academicService;
    private final ReportPdfService reportPdfService;
    private final CurrentUser currentUser;

    public ReportController(AcademicService academicService, ReportPdfService reportPdfService,
                            CurrentUser currentUser) {
        this.academicService = academicService;
        this.reportPdfService = reportPdfService;
        this.currentUser = currentUser;
    }

    @GetMapping("/{id}/report")
    @PreAuthorize("hasAnyRole('ADMIN','FACULTY')")
    public StudentReport report(@PathVariable Long id, @RequestParam(required = false) Integer semester) {
        return academicService.studentReport(id, semester);
    }

    @GetMapping("/{id}/report/pdf")
    @PreAuthorize("hasAnyRole('ADMIN','FACULTY')")
    public ResponseEntity<byte[]> reportPdf(@PathVariable Long id,
                                            @RequestParam(required = false) Integer semester) {
        StudentReport report = academicService.studentReport(id, semester);
        return pdf(report);
    }

    @GetMapping("/me/report")
    @PreAuthorize("hasRole('STUDENT')")
    public StudentReport myReport(@RequestParam(required = false) Integer semester) {
        return academicService.studentReport(currentStudent().getId(), semester);
    }

    @GetMapping("/me/report/pdf")
    @PreAuthorize("hasRole('STUDENT')")
    public ResponseEntity<byte[]> myReportPdf(@RequestParam(required = false) Integer semester) {
        return pdf(academicService.studentReport(currentStudent().getId(), semester));
    }

    private Student currentStudent() {
        User user = currentUser.require();
        if (user.getRole() != Role.STUDENT) {
            throw new NotFoundException("No student record is linked to this account");
        }
        return academicService.studentForUser(user);
    }

    private ResponseEntity<byte[]> pdf(StudentReport report) {
        byte[] content = reportPdfService.render(report);
        String fileName = "report-" + report.rollNo() + ".pdf";
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + fileName + "\"")
                .contentType(MediaType.APPLICATION_PDF)
                .body(content);
    }
}
