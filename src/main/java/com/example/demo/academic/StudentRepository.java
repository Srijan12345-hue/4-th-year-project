package com.example.demo.academic;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface StudentRepository extends JpaRepository<Student, Long> {

    Optional<Student> findByRollNo(String rollNo);

    Optional<Student> findByUserId(Long userId);

    boolean existsByRollNo(String rollNo);

    List<Student> findBySemester(int semester);

    List<Student> findByCourseId(Long courseId);
}
