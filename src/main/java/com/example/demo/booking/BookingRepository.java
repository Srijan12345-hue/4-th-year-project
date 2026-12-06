package com.example.demo.booking;

import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;

public interface BookingRepository extends JpaRepository<Booking, Long> {

    List<Booking> findAllByOrderByStartTimeAsc();

    List<Booking> findByStatusOrderByStartTimeAsc(BookingStatus status);

    List<Booking> findByBookedByIdOrderByStartTimeDesc(Long bookedById);

    List<Booking> findByResourceIdOrderByStartTimeAsc(Long resourceId);

    /** Bookings of one resource that overlap the given slot and are still live. */
    List<Booking> findByResourceIdAndStatusInAndStartTimeLessThanAndEndTimeGreaterThan(
            Long resourceId, Collection<BookingStatus> statuses, LocalDateTime end, LocalDateTime start);

    long countByStatus(BookingStatus status);
}
