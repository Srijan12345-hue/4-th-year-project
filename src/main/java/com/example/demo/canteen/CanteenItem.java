package com.example.demo.canteen;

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

/** One dish or drink on the canteen menu. */
@Entity
@Table(name = "canteen_items",
        uniqueConstraints = @UniqueConstraint(name = "uk_canteen_item_name", columnNames = "name"))
@Getter
@Setter
@NoArgsConstructor
public class CanteenItem {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 80)
    private String name;

    /** Breakfast, Lunch, Snacks or Beverage. */
    @Column(nullable = false, length = 30)
    private String category = "SNACKS";

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal price = BigDecimal.ZERO;

    /** False hides the item from students, for example when it is sold out. */
    @Column(nullable = false)
    private boolean available = true;

    @Column(nullable = false)
    private LocalDateTime createdAt = LocalDateTime.now();
}
