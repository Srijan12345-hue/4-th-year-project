package com.example.demo.transport;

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

/** One student on one bus route. A student has at most one seat. */
@Entity
@Table(name = "transport_allocations",
        uniqueConstraints = @UniqueConstraint(name = "uk_transport_allocation_student", columnNames = "student_id"))
@Getter
@Setter
@NoArgsConstructor
public class TransportAllocation {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "student_id", nullable = false)
    private Long studentId;

    @Column(name = "route_id", nullable = false)
    private Long routeId;

    /** The stop where the student boards the bus. */
    @Column(name = "stop_name", length = 120)
    private String stopName;

    @Column(nullable = false)
    private LocalDateTime allocatedAt = LocalDateTime.now();
}
