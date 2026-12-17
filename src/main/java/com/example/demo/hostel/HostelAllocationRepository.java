package com.example.demo.hostel;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface HostelAllocationRepository extends JpaRepository<HostelAllocation, Long> {

    Optional<HostelAllocation> findByStudentId(Long studentId);

    long countByRoomId(Long roomId);

    Optional<HostelAllocation> findByRoomIdAndBedNumber(Long roomId, Integer bedNumber);
}
