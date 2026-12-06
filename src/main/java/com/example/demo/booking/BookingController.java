package com.example.demo.booking;

import com.example.demo.security.CurrentUser;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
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
@RequestMapping("/api/bookings")
public class BookingController {

    private final BookingService bookingService;
    private final CurrentUser currentUser;

    public BookingController(BookingService bookingService, CurrentUser currentUser) {
        this.bookingService = bookingService;
        this.currentUser = currentUser;
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN','FACULTY')")
    public List<Booking> all(@RequestParam(required = false) BookingStatus status) {
        return bookingService.all(status);
    }

    @GetMapping("/mine")
    public List<Booking> mine() {
        return bookingService.mine(currentUser.require());
    }

    @GetMapping("/{id}")
    public Booking get(@PathVariable Long id) {
        return bookingService.get(id);
    }

    @GetMapping("/resource/{resourceId}")
    public List<Booking> forResource(@PathVariable Long resourceId) {
        return bookingService.forResource(resourceId);
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('STUDENT','FACULTY','ADMIN')")
    public ResponseEntity<Booking> create(@RequestBody BookingService.BookingRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(bookingService.create(request, currentUser.require()));
    }

    @PostMapping("/{id}/approve")
    @PreAuthorize("hasAnyRole('ADMIN','FACULTY')")
    public Booking approve(@PathVariable Long id) {
        return bookingService.approve(id, currentUser.require());
    }

    @PostMapping("/{id}/reject")
    @PreAuthorize("hasAnyRole('ADMIN','FACULTY')")
    public Booking reject(@PathVariable Long id) {
        return bookingService.reject(id, currentUser.require());
    }

    @PostMapping("/{id}/cancel")
    public Booking cancel(@PathVariable Long id) {
        return bookingService.cancel(id, currentUser.require());
    }
}
