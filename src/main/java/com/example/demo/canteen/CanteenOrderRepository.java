package com.example.demo.canteen;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface CanteenOrderRepository extends JpaRepository<CanteenOrder, Long> {

    List<CanteenOrder> findAllByOrderByOrderedAtDesc();

    List<CanteenOrder> findByStudentIdOrderByOrderedAtDesc(Long studentId);

    void deleteByStudentId(Long studentId);
}
