package com.example.demo.exam;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

public record ExamView(Long id,
                       Long courseId,
                       String courseCode,
                       String courseName,
                       String title,
                       ExamType examType,
                       LocalDate examDate,
                       LocalTime startTime,
                       LocalTime endTime,
                       String venue,
                       String section,
                       Integer year,
                       Integer maxMarks,
                       String notes,
                       String createdByName,
                       LocalDateTime createdAt) {
}
