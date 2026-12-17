package com.example.demo.assignment;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface AssignmentSubmissionRepository extends JpaRepository<AssignmentSubmission, Long> {

    Optional<AssignmentSubmission> findByAssignmentIdAndStudentId(Long assignmentId, Long studentId);

    List<AssignmentSubmission> findByStudentId(Long studentId);

    List<AssignmentSubmission> findByAssignmentId(Long assignmentId);

    void deleteByStudentId(Long studentId);

    void deleteByAssignmentId(Long assignmentId);

    void deleteByAssignmentIdIn(Collection<Long> assignmentIds);
}
