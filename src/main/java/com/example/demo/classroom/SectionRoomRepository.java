package com.example.demo.classroom;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface SectionRoomRepository extends JpaRepository<SectionRoom, Long> {

    Optional<SectionRoom> findBySectionAndYearAndKind(String section, Integer year, RoomKind kind);

    List<SectionRoom> findBySectionAndYear(String section, Integer year);

    long countByRoomId(Long roomId);
}
