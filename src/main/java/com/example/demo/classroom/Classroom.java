package com.example.demo.classroom;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

/** One classroom or one lab that the college can give to a section. */
@Entity
@Table(name = "classrooms",
        uniqueConstraints = @UniqueConstraint(name = "uk_classroom_number", columnNames = "room_number"))
@Getter
@Setter
@NoArgsConstructor
public class Classroom {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** The number written on the door, for example A-101 or LAB-2. */
    @Column(name = "room_number", nullable = false, length = 40)
    private String number;

    @Column(length = 120)
    private String building;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private RoomKind kind = RoomKind.CLASSROOM;

    @Column(nullable = false)
    private Integer capacity = 60;

    @Column(nullable = false)
    private boolean active = true;

    @Column(nullable = false)
    private LocalDateTime createdAt = LocalDateTime.now();
}
