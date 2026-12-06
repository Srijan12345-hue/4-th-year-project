package com.example.demo.booking;

import com.example.demo.security.CurrentUser;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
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
@RequestMapping("/api/resources")
public class ResourceController {

    private final BookingService bookingService;
    private final CurrentUser currentUser;

    public ResourceController(BookingService bookingService, CurrentUser currentUser) {
        this.bookingService = bookingService;
        this.currentUser = currentUser;
    }

    @GetMapping
    public List<CampusResource> list(@RequestParam(required = false) ResourceType type) {
        return bookingService.resources(type);
    }

    @GetMapping("/{id}")
    public CampusResource get(@PathVariable Long id) {
        return bookingService.resource(id);
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<CampusResource> create(@RequestBody BookingService.ResourceRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(bookingService.createResource(request, currentUser.require()));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public CampusResource update(@PathVariable Long id, @RequestBody BookingService.ResourceRequest request) {
        return bookingService.updateResource(id, request, currentUser.require());
    }
}
