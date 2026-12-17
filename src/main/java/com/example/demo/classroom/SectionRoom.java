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

/**
 * The room that one section uses. A section is a section letter plus the year of study,
 * for example section A of year 2. It can have one classroom and one lab.
 */
@Entity
@Table(name = "section_rooms",
        uniqueConstraints = @UniqueConstraint(name = "uk_section_room_section",
                columnNames = {"section", "study_year", "kind"}))
@Getter
@Setter
@NoArgsConstructor
public class SectionRoom {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 20)
    private String section;

    @Column(name = "study_year", nullable = false)
    private Integer year;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private RoomKind kind = RoomKind.CLASSROOM;

    @Column(name = "room_id", nullable = false)
    private Long roomId;

    @Column(nullable = false)
    private LocalDateTime allottedAt = LocalDateTime.now();
}
