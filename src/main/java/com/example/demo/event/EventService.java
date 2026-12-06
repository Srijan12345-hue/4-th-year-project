package com.example.demo.event;

import com.example.demo.analytics.AuditLogService;
import com.example.demo.common.BadRequestException;
import com.example.demo.common.NotFoundException;
import com.example.demo.user.User;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class EventService {

    private final CampusEventRepository events;
    private final AuditLogService auditLog;

    public EventService(CampusEventRepository events, AuditLogService auditLog) {
        this.events = events;
        this.auditLog = auditLog;
    }

    /** Calendar feed; defaults to the next 30 days. */
    @Transactional(readOnly = true)
    public List<CampusEvent> range(LocalDateTime from, LocalDateTime to) {
        LocalDateTime start = from == null ? LocalDateTime.now() : from;
        LocalDateTime end = to == null ? start.plusDays(30) : to;
        if (end.isBefore(start)) {
            throw new BadRequestException("The end of the range cannot be before its start");
        }
        return events.findByStartTimeBetweenOrderByStartTimeAsc(start, end);
    }

    @Transactional(readOnly = true)
    public List<CampusEvent> all() {
        return events.findAllByOrderByStartTimeAsc();
    }

    @Transactional(readOnly = true)
    public CampusEvent get(Long id) {
        return events.findById(id).orElseThrow(() -> new NotFoundException("Event " + id + " was not found"));
    }

    @Transactional
    public CampusEvent create(EventRequest request, User author) {
        validate(request);
        CampusEvent event = new CampusEvent();
        apply(event, request);
        event.setCreatedById(author.getId());
        event.setCreatedByName(author.getFullName());
        CampusEvent saved = events.save(event);
        auditLog.record(author, "EVENT_CREATED", "event", "Event '" + saved.getTitle() + "' created", "internal");
        return saved;
    }

    @Transactional
    public CampusEvent update(Long id, EventRequest request, User author) {
        CampusEvent event = get(id);
        validate(request);
        apply(event, request);
        CampusEvent saved = events.save(event);
        auditLog.record(author, "EVENT_UPDATED", "event", "Event '" + saved.getTitle() + "' updated", "internal");
        return saved;
    }

    @Transactional
    public void delete(Long id, User author) {
        CampusEvent event = get(id);
        events.delete(event);
        auditLog.record(author, "EVENT_DELETED", "event", "Event '" + event.getTitle() + "' deleted", "internal");
    }

    private void validate(EventRequest request) {
        if (request == null || request.title() == null || request.title().isBlank()) {
            throw new BadRequestException("An event title is required");
        }
        if (request.startTime() == null || request.endTime() == null) {
            throw new BadRequestException("Event startTime and endTime are required");
        }
        if (!request.endTime().isAfter(request.startTime())) {
            throw new BadRequestException("The event must end after it starts");
        }
    }

    private void apply(CampusEvent event, EventRequest request) {
        event.setTitle(request.title().trim());
        event.setDescription(request.description());
        event.setVenue(request.venue());
        event.setStartTime(request.startTime());
        event.setEndTime(request.endTime());
        event.setCategory(request.category() == null ? EventCategory.OTHER : request.category());
    }

    public record EventRequest(String title, String description, String venue, LocalDateTime startTime,
                               LocalDateTime endTime, EventCategory category) {
    }
}
