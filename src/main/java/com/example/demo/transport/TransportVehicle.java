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

/** One college bus: its number, its driver and how many students it can carry. */
@Entity
@Table(name = "transport_vehicles",
        uniqueConstraints = @UniqueConstraint(name = "uk_transport_vehicle_name", columnNames = "name"))
@Getter
@Setter
@NoArgsConstructor
public class TransportVehicle {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** For example "Bus 1". */
    @Column(nullable = false, length = 60)
    private String name;

    /** The plate number of the bus. */
    @Column(name = "registration_no", length = 30)
    private String registrationNo;

    @Column(name = "driver_name", length = 100)
    private String driverName;

    @Column(name = "driver_phone", length = 30)
    private String driverPhone;

    @Column(nullable = false)
    private Integer capacity = 40;

    /** False keeps the bus out of use, for example when it is being repaired. */
    @Column(nullable = false)
    private boolean active = true;

    @Column(nullable = false)
    private LocalDateTime createdAt = LocalDateTime.now();
}
