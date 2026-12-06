package com.example.demo.academic;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface FacultyRepository extends JpaRepository<Faculty, Long> {

    Optional<Faculty> findByUserId(Long userId);

    boolean existsByEmpId(String empId);

    List<Faculty> findByDepartment(String department);
}
