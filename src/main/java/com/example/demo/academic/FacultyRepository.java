package com.example.demo.academic;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface FacultyRepository extends JpaRepository<Faculty, Long> {

    boolean existsByEmpId(String empId);

    Optional<Faculty> findByUserId(Long userId);
}
