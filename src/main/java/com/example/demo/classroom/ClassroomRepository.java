package com.example.demo.classroom;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ClassroomRepository extends JpaRepository<Classroom, Long> {

    Optional<Classroom> findByNumberIgnoreCase(String number);

    List<Classroom> findAllByOrderByKindAscNumberAsc();
}
