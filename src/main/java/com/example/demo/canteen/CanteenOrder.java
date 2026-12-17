package com.example.demo.canteen;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** One order of one menu item placed by one student. */
@Entity
@Table(name = "canteen_orders")
@Getter
@Setter
@NoArgsConstructor
public class CanteenOrder {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "student_id", nullable = false)
    private Long studentId;

    @Column(name = "item_id")
    private Long itemId;

    /** The item name and price are copied here, so an old order keeps its values. */
    @Column(name = "item_name", nullable = false, length = 80)
    private String itemName;

    @Column(name = "unit_price", nullable = false, precision = 10, scale = 2)
    private BigDecimal unitPrice = BigDecimal.ZERO;

    @Column(nullable = false)
    private Integer quantity = 1;

    /** PLACED, READY, SERVED or CANCELLED. */
    @Column(nullable = false, length = 20)
    private String status = "PLACED";

    @Column(nullable = false)
    private LocalDateTime orderedAt = LocalDateTime.now();

    private LocalDateTime updatedAt = LocalDateTime.now();

    public BigDecimal total() {
        return unitPrice.multiply(BigDecimal.valueOf(quantity == null ? 0 : quantity));
    }
}
