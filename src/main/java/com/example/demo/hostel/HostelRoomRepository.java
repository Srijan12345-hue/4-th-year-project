package com.example.demo.hostel;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface HostelRoomRepository extends JpaRepository<HostelRoom, Long> {

    List<HostelRoom> findByHostelIdOrderByRoomNumberAsc(Long hostelId);

    List<HostelRoom> findAllByOrderByHostelIdAscRoomNumberAsc();

    Optional<HostelRoom> findByHostelIdAndRoomNumberIgnoreCase(Long hostelId, String roomNumber);

    long countByHostelId(Long hostelId);
}
