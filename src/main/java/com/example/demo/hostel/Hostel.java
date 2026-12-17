package com.example.demo.hostel;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

/** One hostel building: a name, a type (boys, girls or both) and the warden. */
@Entity
@Table(name = "hostels")
@Getter
@Setter
@NoArgsConstructor
public class Hostel {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 120)
    private String name;

    /** BOYS, GIRLS or COED. */
    @Column(length = 20)
    private String type = "COED";

    @Column(length = 120)
    private String wardenName;

    @Column(length = 30)
    private String wardenPhone;

    @Column(nullable = false)
    private LocalDateTime createdAt = LocalDateTime.now();
}
