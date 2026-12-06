package com.example.demo.notice;

import com.example.demo.analytics.AuditLogService;
import com.example.demo.common.BadRequestException;
import com.example.demo.common.NotFoundException;
import com.example.demo.user.Role;
import com.example.demo.user.User;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.Set;

@Service
public class NoticeService {

    private final NoticeRepository notices;
    private final ApplicationEventPublisher events;
    private final AuditLogService auditLog;

    public NoticeService(NoticeRepository notices, ApplicationEventPublisher events, AuditLogService auditLog) {
        this.notices = notices;
        this.events = events;
        this.auditLog = auditLog;
    }

    /** Notices visible to a role right now (validity window applied). */
    @Transactional(readOnly = true)
    public List<Notice> visibleTo(User user) {
        LocalDate today = LocalDate.now();
        return notices.findByOrderByCreatedAtDesc().stream()
                .filter(notice -> notice.roles().isEmpty() || notice.roles().contains(user.getRole()))
                .filter(notice -> notice.getValidFrom() == null || !notice.getValidFrom().isAfter(today))
                .filter(notice -> notice.getValidTo() == null || !notice.getValidTo().isBefore(today))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<Notice> all() {
        return notices.findByOrderByCreatedAtDesc();
    }

    @Transactional(readOnly = true)
    public Notice get(Long id) {
        return notices.findById(id).orElseThrow(() -> new NotFoundException("Notice " + id + " was not found"));
    }

    @Transactional
    public Notice create(NoticeRequest request, User author) {
        validate(request);
        Notice notice = new Notice();
        apply(notice, request);
        notice.setCreatedById(author.getId());
        notice.setCreatedByName(author.getFullName());
        Notice saved = notices.save(notice);
        auditLog.record(author, "NOTICE_CREATED", "notice", "Notice '" + saved.getTitle() + "' published",
                "internal");
        events.publishEvent(new NoticeCreatedEvent(saved.getId(), saved.getTitle(), saved.getBody(),
                saved.roles(), author.getFullName()));
        return saved;
    }

    @Transactional
    public Notice update(Long id, NoticeRequest request, User author) {
        Notice notice = get(id);
        validate(request);
        apply(notice, request);
        Notice saved = notices.save(notice);
        auditLog.record(author, "NOTICE_UPDATED", "notice", "Notice '" + saved.getTitle() + "' updated", "internal");
        return saved;
    }

    @Transactional
    public void delete(Long id, User author) {
        Notice notice = get(id);
        notices.delete(notice);
        auditLog.record(author, "NOTICE_DELETED", "notice", "Notice '" + notice.getTitle() + "' deleted", "internal");
    }

    private void validate(NoticeRequest request) {
        if (request == null || request.title() == null || request.title().isBlank()) {
            throw new BadRequestException("A notice title is required");
        }
        if (request.body() == null || request.body().isBlank()) {
            throw new BadRequestException("A notice body is required");
        }
        if (request.validFrom() != null && request.validTo() != null
                && request.validTo().isBefore(request.validFrom())) {
            throw new BadRequestException("validTo cannot be before validFrom");
        }
    }

    private void apply(Notice notice, NoticeRequest request) {
        notice.setTitle(request.title().trim());
        notice.setBody(request.body().trim());
        notice.setValidFrom(request.validFrom());
        notice.setValidTo(request.validTo());
        Set<Role> roles = request.roles() == null ? Set.of() : Set.copyOf(request.roles());
        notice.setRoles(roles);
    }

    public record NoticeRequest(String title, String body, Set<Role> roles, LocalDate validFrom, LocalDate validTo) {
    }
}
