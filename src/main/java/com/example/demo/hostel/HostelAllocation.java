package com.example.demo.hostel;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

/** One student in one bed of one room. A student has at most one allocation. */
@Entity
@Table(name = "hostel_allocations",
        uniqueConstraints = @UniqueConstraint(name = "uk_hostel_allocation_student", columnNames = "student_id"))
@Getter
@Setter
@NoArgsConstructor
public class HostelAllocation {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "student_id", nullable = false)
    private Long studentId;

    @Column(name = "room_id", nullable = false)
    private Long roomId;

    /** Bed number inside the room, from 1 to the room capacity. */
    @Column(nullable = false)
    private Integer bedNumber = 1;

    @Column(nullable = false)
    private LocalDateTime allocatedAt = LocalDateTime.now();
}
