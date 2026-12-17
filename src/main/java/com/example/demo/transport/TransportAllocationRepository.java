package com.example.demo.transport;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface TransportAllocationRepository extends JpaRepository<TransportAllocation, Long> {

    Optional<TransportAllocation> findByStudentId(Long studentId);

    List<TransportAllocation> findByRouteId(Long routeId);

    long countByRouteId(Long routeId);

    void deleteByStudentId(Long studentId);
}
