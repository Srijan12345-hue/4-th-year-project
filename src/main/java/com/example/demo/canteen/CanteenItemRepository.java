package com.example.demo.canteen;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface CanteenItemRepository extends JpaRepository<CanteenItem, Long> {

    Optional<CanteenItem> findByNameIgnoreCase(String name);

    List<CanteenItem> findAllByOrderByCategoryAscNameAsc();
}
