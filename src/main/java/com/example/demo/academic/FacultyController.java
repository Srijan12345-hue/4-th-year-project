package com.example.demo.academic;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/faculty")
public class FacultyController {

    private final AcademicService academicService;

    public FacultyController(AcademicService academicService) {
        this.academicService = academicService;
    }

    @GetMapping
    public List<Faculty> list() {
        return academicService.listFaculty();
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public Faculty create(@RequestBody AcademicService.FacultyRequest request) {
        return academicService.createFaculty(request);
    }
}
