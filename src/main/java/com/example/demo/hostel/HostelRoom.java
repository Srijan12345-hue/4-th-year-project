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

/** One room in a hostel. The capacity is the number of beds in the room. */
@Entity
@Table(name = "hostel_rooms",
        uniqueConstraints = @UniqueConstraint(name = "uk_hostel_room_number", columnNames = {"hostel_id", "room_number"}))
@Getter
@Setter
@NoArgsConstructor
public class HostelRoom {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "hostel_id", nullable = false)
    private Long hostelId;

    @Column(name = "room_number", nullable = false, length = 30)
    private String roomNumber;

    private Integer floor = 0;

    /** Number of beds in this room. */
    @Column(nullable = false)
    private Integer capacity = 1;

    @Column(nullable = false)
    private LocalDateTime createdAt = LocalDateTime.now();
}
