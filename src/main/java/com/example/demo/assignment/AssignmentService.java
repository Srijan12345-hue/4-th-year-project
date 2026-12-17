package com.example.demo.assignment;

import com.example.demo.academic.Course;
import com.example.demo.academic.CourseRepository;
import com.example.demo.academic.Enrollment;
import com.example.demo.academic.EnrollmentRepository;
import com.example.demo.academic.Student;
import com.example.demo.academic.StudentRepository;
import com.example.demo.common.BadRequestException;
import com.example.demo.common.ForbiddenException;
import com.example.demo.common.NotFoundException;
import com.example.demo.user.User;
import com.example.demo.user.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/** Assignments that faculty give for a subject, and the work that students mark as done. */
@Service
public class AssignmentService {

    private static final int MAX_TITLE = 150;
    private static final int MAX_INSTRUCTIONS = 2000;
    private static final int MAX_NOTE = 1000;

    private final AssignmentRepository assignments;
    private final AssignmentSubmissionRepository submissions;
    private final CourseRepository courses;
    private final StudentRepository students;
    private final EnrollmentRepository enrollments;
    private final UserRepository users;

    public AssignmentService(AssignmentRepository assignments, AssignmentSubmissionRepository submissions,
                             CourseRepository courses, StudentRepository students,
                             EnrollmentRepository enrollments, UserRepository users) {
        this.assignments = assignments;
        this.submissions = submissions;
        this.courses = courses;
        this.students = students;
        this.enrollments = enrollments;
        this.users = users;
    }

    // ------------------------------------------------------------------ office

    /** Every assignment with the number of students who must do it and who did it. */
    @Transactional(readOnly = true)
    public List<AssignmentView> listAll() {
        Map<Long, Course> courseById = courses.findAll().stream()
                .collect(Collectors.toMap(Course::getId, Function.identity()));
        Map<Long, Long> enrolledByCourse = enrollments.findAll().stream()
                .collect(Collectors.groupingBy(Enrollment::getCourseId, Collectors.counting()));
        Map<Long, Long> doneByAssignment = submissions.findAll().stream()
                .collect(Collectors.groupingBy(AssignmentSubmission::getAssignmentId, Collectors.counting()));
        Map<Long, String> userNameById = users.findAll().stream()
                .collect(Collectors.toMap(User::getId, user -> user.getFullName() == null
                        ? user.getEmail() : user.getFullName(), (a, b) -> a));

        return assignments.findAll().stream()
                .filter(assignment -> courseById.containsKey(assignment.getCourseId()))
                .sorted(byDueDate())
                .map(assignment -> {
                    Course course = courseById.get(assignment.getCourseId());
                    int total = (int) (long) enrolledByCourse.getOrDefault(course.getId(), 0L);
                    int done = (int) (long) doneByAssignment.getOrDefault(assignment.getId(), 0L);
                    return new AssignmentView(assignment.getId(), course.getId(), course.getCode(),
                            course.getName(), assignment.getTitle(), assignment.getInstructions(),
                            assignment.getDueDate(),
                            assignment.getCreatedByUserId() == null ? null
                                    : userNameById.get(assignment.getCreatedByUserId()),
                            assignment.getCreatedAt(), total, done, Math.max(0, total - done));
                })
                .toList();
    }

    @Transactional
    public AssignmentView create(User user, AssignmentRequest request) {
        validate(request);
        Assignment assignment = new Assignment();
        apply(assignment, request);
        assignment.setCreatedByUserId(user.getId());
        Assignment saved = assignments.save(assignment);
        return viewOff(saved);
    }

    @Transactional
    public AssignmentView update(Long id, AssignmentRequest request) {
        Assignment assignment = getAssignment(id);
        validate(request);
        apply(assignment, request);
        assignment.setUpdatedAt(LocalDateTime.now());
        return viewOff(assignments.save(assignment));
    }

    @Transactional
    public void delete(Long id) {
        Assignment assignment = getAssignment(id);
        submissions.deleteByAssignmentId(assignment.getId());
        assignments.delete(assignment);
    }

    /** Removes the assignments of a course and the work done for them. */
    @Transactional
    public void deleteForCourse(Long courseId) {
        List<Long> ids = assignments.findByCourseId(courseId).stream()
                .map(Assignment::getId)
                .toList();
        if (!ids.isEmpty()) {
            submissions.deleteByAssignmentIdIn(ids);
        }
        assignments.deleteByCourseId(courseId);
    }

    /** Removes the work of a deleted student. */
    @Transactional
    public void deleteForStudent(Long studentId) {
        submissions.deleteByStudentId(studentId);
    }

    /** Every student in the subject and whether that student did the assignment. */
    @Transactional(readOnly = true)
    public List<SubmissionView> submissions(Long assignmentId) {
        Assignment assignment = getAssignment(assignmentId);
        Map<Long, AssignmentSubmission> byStudent = submissions.findByAssignmentId(assignmentId).stream()
                .collect(Collectors.toMap(AssignmentSubmission::getStudentId, Function.identity(), (a, b) -> a));

        return enrollments.findByCourseId(assignment.getCourseId()).stream()
                .map(enrollment -> students.findById(enrollment.getStudentId()).orElse(null))
                .filter(Objects::nonNull)
                .sorted(Comparator.comparing(Student::getRollNo, Comparator.nullsLast(String::compareToIgnoreCase)))
                .map(student -> {
                    AssignmentSubmission submission = byStudent.get(student.getId());
                    return new SubmissionView(student.getId(), student.getFullName(), student.getRollNo(),
                            submission != null,
                            submission == null ? null : submission.getNote(),
                            submission == null ? null : submission.getSubmittedAt());
                })
                .toList();
    }

    // ----------------------------------------------------------------- student

    /** The assignments of the subjects that this student is enrolled in. */
    @Transactional(readOnly = true)
    public List<MyAssignmentView> myAssignments(User user) {
        Student student = students.findByUserId(user.getId())
                .orElseThrow(() -> new NotFoundException("No student record is linked to this account"));

        Set<Long> courseIds = enrollments.findByStudentId(student.getId()).stream()
                .map(Enrollment::getCourseId)
                .collect(Collectors.toSet());
        if (courseIds.isEmpty()) {
            return List.of();
        }

        Map<Long, Course> courseById = courses.findAll().stream()
                .filter(course -> courseIds.contains(course.getId()))
                .collect(Collectors.toMap(Course::getId, Function.identity()));
        Map<Long, AssignmentSubmission> mine = submissions.findByStudentId(student.getId()).stream()
                .collect(Collectors.toMap(AssignmentSubmission::getAssignmentId, Function.identity(), (a, b) -> a));

        return assignments.findAll().stream()
                .filter(assignment -> courseById.containsKey(assignment.getCourseId()))
                .sorted(byDueDate())
                .map(assignment -> {
                    Course course = courseById.get(assignment.getCourseId());
                    AssignmentSubmission submission = mine.get(assignment.getId());
                    return new MyAssignmentView(assignment.getId(), course.getId(), course.getCode(), course.getName(),
                            assignment.getTitle(), assignment.getInstructions(), assignment.getDueDate(),
                            submission != null,
                            submission == null ? null : submission.getNote(),
                            submission == null ? null : submission.getSubmittedAt());
                })
                .toList();
    }

    /** The student marks the assigned work as done. */
    @Transactional
    public MyAssignmentView submit(User user, Long assignmentId, SubmitRequest request) {
        Student student = students.findByUserId(user.getId())
                .orElseThrow(() -> new NotFoundException("No student record is linked to this account"));
        Assignment assignment = getAssignment(assignmentId);

        if (!enrollments.existsByStudentIdAndCourseId(student.getId(), assignment.getCourseId())) {
            throw new ForbiddenException("This assignment is not for your subjects");
        }

        String note = request == null ? null : trimToNull(request.note());
        if (note != null && note.length() > MAX_NOTE) {
            throw new BadRequestException("Keep the note under " + MAX_NOTE + " characters");
        }

        AssignmentSubmission submission = submissions
                .findByAssignmentIdAndStudentId(assignment.getId(), student.getId())
                .orElseGet(() -> {
                    AssignmentSubmission fresh = new AssignmentSubmission();
                    fresh.setAssignmentId(assignment.getId());
                    fresh.setStudentId(student.getId());
                    return fresh;
                });
        submission.setStatus("DONE");
        submission.setNote(note);
        submission.setSubmittedAt(LocalDateTime.now());
        submissions.save(submission);

        Course course = courses.findById(assignment.getCourseId()).orElse(null);
        return new MyAssignmentView(assignment.getId(),
                assignment.getCourseId(),
                course == null ? null : course.getCode(),
                course == null ? null : course.getName(),
                assignment.getTitle(), assignment.getInstructions(), assignment.getDueDate(), true,
                submission.getNote(), submission.getSubmittedAt());
    }

    // ------------------------------------------------------------------ helpers

    private Assignment getAssignment(Long id) {
        return assignments.findById(id)
                .orElseThrow(() -> new NotFoundException("Assignment " + id + " was not found"));
    }

    private void validate(AssignmentRequest request) {
        if (request == null || request.courseId() == null) {
            throw new BadRequestException("Choose the subject of the assignment");
        }
        if (courses.findById(request.courseId()).isEmpty()) {
            throw new NotFoundException("Course " + request.courseId() + " was not found");
        }
        if (request.title() == null || request.title().isBlank()) {
            throw new BadRequestException("An assignment title is required");
        }
        if (request.title().trim().length() > MAX_TITLE) {
            throw new BadRequestException("Keep the title under " + MAX_TITLE + " characters");
        }
        if (request.instructions() != null && request.instructions().trim().length() > MAX_INSTRUCTIONS) {
            throw new BadRequestException("Keep the instructions under " + MAX_INSTRUCTIONS + " characters");
        }
    }

    private void apply(Assignment assignment, AssignmentRequest request) {
        assignment.setCourseId(request.courseId());
        assignment.setTitle(request.title().trim());
        assignment.setInstructions(trimToNull(request.instructions()));
        assignment.setDueDate(request.dueDate());
    }

    private AssignmentView viewOff(Assignment assignment) {
        Course course = courses.findById(assignment.getCourseId()).orElse(null);
        int total = course == null ? 0 : (int) enrollments.countByCourseId(course.getId());
        int done = (int) submissions.findByAssignmentId(assignment.getId()).size();
        String creator = assignment.getCreatedByUserId() == null ? null
                : users.findById(assignment.getCreatedByUserId())
                        .map(user -> user.getFullName() == null ? user.getEmail() : user.getFullName())
                        .orElse(null);
        return new AssignmentView(assignment.getId(),
                assignment.getCourseId(),
                course == null ? null : course.getCode(),
                course == null ? null : course.getName(),
                assignment.getTitle(), assignment.getInstructions(), assignment.getDueDate(),
                creator, assignment.getCreatedAt(), total, done, Math.max(0, total - done));
    }

    private static Comparator<Assignment> byDueDate() {
        return Comparator.comparing(Assignment::getDueDate, Comparator.nullsLast(LocalDate::compareTo))
                .thenComparing(Assignment::getCreatedAt, Comparator.nullsLast(Comparator.reverseOrder()));
    }

    private static String trimToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    // -------------------------------------------------------------------- views

    public record AssignmentView(Long id, Long courseId, String courseCode, String courseName, String title,
                                 String instructions, LocalDate dueDate, String createdByName,
                                 LocalDateTime createdAt, int students, int done, int pending) {
    }

    public record MyAssignmentView(Long id, Long courseId, String courseCode, String courseName, String title,
                                   String instructions, LocalDate dueDate, boolean done, String note,
                                   LocalDateTime submittedAt) {
    }

    public record SubmissionView(Long studentId, String studentName, String rollNo, boolean done, String note,
                                 LocalDateTime submittedAt) {
    }

    public record AssignmentRequest(Long courseId, String title, String instructions, LocalDate dueDate) {
    }

    public record SubmitRequest(String note) {
    }
}
