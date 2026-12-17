package com.example.demo.hostel;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface HostelAllocationRepository extends JpaRepository<HostelAllocation, Long> {

    Optional<HostelAllocation> findByStudentId(Long studentId);

    List<HostelAllocation> findByRoomId(Long roomId);

    long countByRoomId(Long roomId);

    Optional<HostelAllocation> findByRoomIdAndBedNumber(Long roomId, Integer bedNumber);
}
