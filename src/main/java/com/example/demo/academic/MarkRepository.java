package com.example.demo.academic;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface MarkRepository extends JpaRepository<Mark, Long> {

    List<Mark> findByStudentId(Long studentId);

    List<Mark> findByStudentIdAndCourseId(Long studentId, Long courseId);

    List<Mark> findByCourseId(Long courseId);

    Optional<Mark> findByStudentIdAndCourseIdAndAssessmentType(Long studentId, Long courseId, String assessmentType);

    long countByCourseId(Long courseId);
}
