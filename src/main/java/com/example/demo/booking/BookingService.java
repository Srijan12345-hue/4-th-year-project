package com.example.demo.booking;

import com.example.demo.analytics.AuditLogService;
import com.example.demo.common.BadRequestException;
import com.example.demo.common.ConflictException;
import com.example.demo.common.ForbiddenException;
import com.example.demo.common.NotFoundException;
import com.example.demo.user.Role;
import com.example.demo.user.User;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class BookingService {

    private static final List<BookingStatus> BLOCKING_STATUSES =
            List.of(BookingStatus.PENDING, BookingStatus.CONFIRMED);

    private final BookingRepository bookings;
    private final CampusResourceRepository resources;
    private final AuditLogService auditLog;

    public BookingService(BookingRepository bookings, CampusResourceRepository resources, AuditLogService auditLog) {
        this.bookings = bookings;
        this.resources = resources;
        this.auditLog = auditLog;
    }

    // ---------------------------------------------------------------- resources

    @Transactional(readOnly = true)
    public List<CampusResource> resources(ResourceType type) {
        return type == null ? resources.findByActiveTrue() : resources.findByType(type);
    }

    @Transactional(readOnly = true)
    public CampusResource resource(Long id) {
        return resources.findById(id)
                .orElseThrow(() -> new NotFoundException("Resource " + id + " was not found"));
    }

    @Transactional
    public CampusResource createResource(ResourceRequest request, User actor) {
        validateResource(request);
        CampusResource resource = new CampusResource();
        apply(resource, request);
        CampusResource saved = resources.save(resource);
        auditLog.record(actor, "RESOURCE_CREATED", "booking",
                "Resource '" + saved.getName() + "' created", "internal");
        return saved;
    }

    @Transactional
    public CampusResource updateResource(Long id, ResourceRequest request, User actor) {
        CampusResource resource = resource(id);
        validateResource(request);
        apply(resource, request);
        CampusResource saved = resources.save(resource);
        auditLog.record(actor, "RESOURCE_UPDATED", "booking",
                "Resource '" + saved.getName() + "' updated", "internal");
        return saved;
    }

    // ---------------------------------------------------------------- bookings

    @Transactional(readOnly = true)
    public List<Booking> all(BookingStatus status) {
        return status == null ? bookings.findAllByOrderByStartTimeAsc()
                : bookings.findByStatusOrderByStartTimeAsc(status);
    }

    @Transactional(readOnly = true)
    public Booking get(Long id) {
        return bookings.findById(id)
                .orElseThrow(() -> new NotFoundException("Booking " + id + " was not found"));
    }

    @Transactional(readOnly = true)
    public List<Booking> mine(User user) {
        return bookings.findByBookedByIdOrderByStartTimeDesc(user.getId());
    }

    @Transactional(readOnly = true)
    public List<Booking> forResource(Long resourceId) {
        resource(resourceId);
        return bookings.findByResourceIdOrderByStartTimeAsc(resourceId);
    }

    /** Request a slot; the booking stays PENDING until a faculty member or an admin approves it. */
    @Transactional
    public Booking create(BookingRequest request, User user) {
        if (request == null || request.resourceId() == null) {
            throw new BadRequestException("A resourceId is required");
        }
        if (request.startTime() == null || request.endTime() == null) {
            throw new BadRequestException("Booking startTime and endTime are required");
        }
        CampusResource resource = resource(request.resourceId());
        if (!resource.isActive()) {
            throw new ConflictException("This resource is not available for booking");
        }
        validateSlot(request.startTime(), request.endTime());
        ensureFree(request.resourceId(), request.startTime(), request.endTime(), null);

        Booking booking = new Booking();
        booking.setResourceId(request.resourceId());
        booking.setBookedById(user.getId());
        booking.setBookedByName(user.getFullName() == null ? user.getEmail() : user.getFullName());
        booking.setPurpose(request.purpose());
        booking.setStartTime(request.startTime());
        booking.setEndTime(request.endTime());
        booking.setStatus(BookingStatus.PENDING);
        Booking saved = bookings.save(booking);
        auditLog.record(user, "BOOKING_CREATED", "booking",
                "Booking #" + saved.getId() + " for '" + resource.getName() + "' requested", "internal");
        return saved;
    }

    @Transactional
    public Booking approve(Long id, User actor) {
        Booking booking = get(id);
        if (booking.getStatus() != BookingStatus.PENDING) {
            throw new ConflictException("Only pending bookings can be approved");
        }
        ensureFree(booking.getResourceId(), booking.getStartTime(), booking.getEndTime(), booking.getId());
        booking.setStatus(BookingStatus.CONFIRMED);
        Booking saved = bookings.save(booking);
        auditLog.record(actor, "BOOKING_APPROVED", "booking",
                "Booking #" + saved.getId() + " approved", "internal");
        return saved;
    }

    @Transactional
    public Booking reject(Long id, User actor) {
        Booking booking = get(id);
        if (booking.getStatus() != BookingStatus.PENDING) {
            throw new ConflictException("Only pending bookings can be rejected");
        }
        booking.setStatus(BookingStatus.REJECTED);
        Booking saved = bookings.save(booking);
        auditLog.record(actor, "BOOKING_REJECTED", "booking",
                "Booking #" + saved.getId() + " rejected", "internal");
        return saved;
    }

    /** The person who booked the slot or an admin can cancel it. */
    @Transactional
    public Booking cancel(Long id, User actor) {
        Booking booking = get(id);
        boolean owner = booking.getBookedById().equals(actor.getId());
        if (!owner && actor.getRole() != Role.ADMIN) {
            throw new ForbiddenException("You can only cancel your own bookings");
        }
        if (booking.getStatus() == BookingStatus.CANCELLED) {
            throw new ConflictException("This booking is already cancelled");
        }
        if (booking.getStatus() == BookingStatus.REJECTED) {
            throw new ConflictException("A rejected booking cannot be cancelled");
        }
        booking.setStatus(BookingStatus.CANCELLED);
        Booking saved = bookings.save(booking);
        auditLog.record(actor, "BOOKING_CANCELLED", "booking",
                "Booking #" + saved.getId() + " cancelled", "internal");
        return saved;
    }

    // ---------------------------------------------------------------- helpers

    private void validateSlot(LocalDateTime start, LocalDateTime end) {
        if (!end.isAfter(start)) {
            throw new BadRequestException("The booking must end after it starts");
        }
        if (end.isBefore(LocalDateTime.now())) {
            throw new BadRequestException("The requested slot is in the past");
        }
    }

    private void ensureFree(Long resourceId, LocalDateTime start, LocalDateTime end, Long ignoreBookingId) {
        boolean taken = bookings
                .findByResourceIdAndStatusInAndStartTimeLessThanAndEndTimeGreaterThan(
                        resourceId, BLOCKING_STATUSES, end, start)
                .stream()
                .anyMatch(existing -> ignoreBookingId == null || !existing.getId().equals(ignoreBookingId));
        if (taken) {
            throw new ConflictException("That resource is already booked for the selected slot");
        }
    }

    private void validateResource(ResourceRequest request) {
        if (request == null || request.name() == null || request.name().isBlank()) {
            throw new BadRequestException("A resource name is required");
        }
        if (request.type() == null) {
            throw new BadRequestException("A resource type is required");
        }
        if (request.capacity() != null && request.capacity() < 1) {
            throw new BadRequestException("Capacity must be at least 1");
        }
    }

    private void apply(CampusResource resource, ResourceRequest request) {
        resource.setName(request.name().trim());
        resource.setType(request.type());
        resource.setCapacity(request.capacity() == null ? 1 : request.capacity());
        resource.setLocation(request.location());
        if (request.active() != null) {
            resource.setActive(request.active());
        }
    }

    public record ResourceRequest(String name, ResourceType type, Integer capacity, String location, Boolean active) {
    }

    public record BookingRequest(Long resourceId, String purpose, LocalDateTime startTime, LocalDateTime endTime) {
    }
}
