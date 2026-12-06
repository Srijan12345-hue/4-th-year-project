package com.example.demo.security;

import org.springframework.data.jpa.repository.Query;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDateTime;
import java.util.List;

public interface EntryLogRepository extends JpaRepository<EntryLog, Long> {

    List<EntryLog> findByUserEmailOrderByTimestampDesc(String email);

    List<EntryLog> findByGateAndTimestampBetweenOrderByTimestampDesc(String gate, LocalDateTime from, LocalDateTime to);

    long countByGateAndTimestampAfter(String gate, LocalDateTime from);

    @Query("SELECT e FROM EntryLog e ORDER BY e.timestamp DESC")
    List<EntryLog> findRecentEntries(int limit);
}