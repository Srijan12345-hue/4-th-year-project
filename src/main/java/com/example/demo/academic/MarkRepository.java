package com.example.demo.academic;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface MarkRepository extends JpaRepository<Mark, Long> {

    List<Mark> findByStudentId(Long studentId);

    List<Mark> findByStudentIdAndCourseId(Long studentId, Long courseId);

    List<Mark> findByCourseId(Long courseId);

    long countByCourseId(Long courseId);
}
