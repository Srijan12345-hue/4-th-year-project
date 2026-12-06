package com.example.demo.event;

import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDateTime;
import java.util.List;

public interface CampusEventRepository extends JpaRepository<CampusEvent, Long> {

    List<CampusEvent> findByStartTimeBetweenOrderByStartTimeAsc(LocalDateTime from, LocalDateTime to);

    List<CampusEvent> findAllByOrderByStartTimeAsc();
}
