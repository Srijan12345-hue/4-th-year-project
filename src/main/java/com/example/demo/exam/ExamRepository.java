package com.example.demo.exam;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ExamRepository extends JpaRepository<Exam, Long> {

    List<Exam> findAllByOrderByExamDateAscStartTimeAsc();

    long countByCourseId(Long courseId);

    void deleteByCourseId(Long courseId);
}
