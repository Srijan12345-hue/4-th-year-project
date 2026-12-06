package com.example.demo.security;

import com.example.demo.security.CurrentUser;
import org.springframework.format.annotation.DateTimeFormat;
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

import java.time.LocalDateTime;
import java.util.List;

@RestController
@RequestMapping("/api/security")
public class EntryLogController {

    private final EntryLogService service;
    private final CurrentUser currentUser;

    public EntryLogController(EntryLogService service, CurrentUser currentUser) {
        this.service = service;
        this.currentUser = currentUser;
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('SECURITY','ADMIN')")
    public ResponseEntity<EntryLog> record(@RequestBody EntryRecordRequest request,
                                          @RequestParam(required = false) String ipAddress) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.record(request.action(), request.gate(),
                request.purpose(), ipAddress, currentUser.require()));
    }

    @GetMapping("/recent/{limit}")
    @PreAuthorize("hasAnyRole('SECURITY','ADMIN')")
    public List<EntryLog> recent(@PathVariable int limit) {
        return service.recent(limit);
    }

    @GetMapping("/by-user")
    @PreAuthorize("hasAnyRole('SECURITY','ADMIN')")
    public List<EntryLog> byUser(@RequestParam(required = false) String email) {
        return service.byUser(email);
    }

    @GetMapping("/by-gate")
    @PreAuthorize("hasAnyRole('SECURITY','ADMIN')")
    public List<EntryLog> byGate(@RequestParam String gate,
                                 @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime from,
                                 @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime to) {
        return service.byGate(gate, from, to);
    }

    public record EntryRecordRequest(String action, String gate, String purpose) {
    }
}