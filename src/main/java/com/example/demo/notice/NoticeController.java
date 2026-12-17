package com.example.demo.notice;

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
@RequestMapping("/api/notices")
public class NoticeController {

    private final NoticeService noticeService;
    private final CurrentUser currentUser;

    public NoticeController(NoticeService noticeService, CurrentUser currentUser) {
        this.noticeService = noticeService;
        this.currentUser = currentUser;
    }

    @GetMapping
    public List<Notice> visible() {
        return noticeService.visibleTo(currentUser.require());
    }

    @GetMapping("/all")
    @PreAuthorize("hasRole('ADMIN')")
    public List<Notice> all() {
        return noticeService.all();
    }

    @GetMapping("/{id}")
    public Notice get(@PathVariable Long id) {
        return noticeService.get(id);
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Notice> create(@RequestBody NoticeService.NoticeRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(noticeService.create(request, currentUser.require()));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public Notice update(@PathVariable Long id, @RequestBody NoticeService.NoticeRequest request) {
        return noticeService.update(id, request, currentUser.require());
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        noticeService.delete(id, currentUser.require());
        return ResponseEntity.noContent().build();
    }
}
