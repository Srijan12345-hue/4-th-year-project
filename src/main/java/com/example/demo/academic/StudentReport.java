package com.example.demo.academic;

import java.util.List;

/** Aggregated semester performance used by the JSON and PDF report endpoints. */
public record StudentReport(Long studentId,
                            String rollNo,
                            String fullName,
                            String department,
                            Integer semester,
                            List<CoursePerformance> courses,
                            AttendanceSummary attendance,
                            double overallPercentage,
                            String overallGrade) {

    public record CoursePerformance(Long courseId,
                                    String courseCode,
                                    String courseName,
                                    Integer credits,
                                    Double averagePercentage,
                                    int assessments,
                                    String grade) {
    }

    public record AttendanceSummary(long present,
                                    long late,
                                    long absent,
                                    long total,
                                    double percentage) {
    }
}
