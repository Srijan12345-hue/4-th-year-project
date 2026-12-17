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

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** One bus route: where it starts, where it ends, its times and the bus that runs it. */
@Entity
@Table(name = "transport_routes",
        uniqueConstraints = @UniqueConstraint(name = "uk_transport_route_name", columnNames = "name"))
@Getter
@Setter
@NoArgsConstructor
public class TransportRoute {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** For example "Route 1 - Railway Station". */
    @Column(nullable = false, length = 120)
    private String name;

    @Column(name = "vehicle_id")
    private Long vehicleId;

    @Column(name = "start_point", length = 120)
    private String startPoint;

    @Column(name = "end_point", length = 120)
    private String endPoint;

    /** The stops in order, written on one line and separated by commas. */
    @Column(length = 500)
    private String stops;

    /** The time the bus leaves the start point, for example 07:30. */
    @Column(length = 10)
    private String departureTime;

    /** The time the bus leaves the campus on the way back. */
    @Column(length = 10)
    private String returnTime;

    /** The bus fee for one semester. */
    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal fee = BigDecimal.ZERO;

    @Column(nullable = false)
    private LocalDateTime createdAt = LocalDateTime.now();
}
