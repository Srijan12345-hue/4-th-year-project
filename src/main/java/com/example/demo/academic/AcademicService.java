package com.example.demo.academic;

import com.example.demo.assignment.Assignment;
import com.example.demo.assignment.AssignmentRepository;
import com.example.demo.assignment.AssignmentSubmissionRepository;
import com.example.demo.canteen.CanteenOrderRepository;
import com.example.demo.common.BadRequestException;
import com.example.demo.common.ConflictException;
import com.example.demo.common.ForbiddenException;
import com.example.demo.common.NotFoundException;
import com.example.demo.exam.ExamRepository;
import com.example.demo.feedback.FeedbackRepository;
import com.example.demo.hostel.HostelAllocationRepository;
import com.example.demo.transport.TransportAllocationRepository;
import com.example.demo.user.AuthService;
import com.example.demo.user.Role;
import com.example.demo.user.User;
import com.example.demo.user.UserRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/** Academic hub: courses, students, enrollments, attendance, marks and reports (report section 5.2). */
@Service
public class AcademicService {

    /** Marks are split into these fixed parts: four for a theory course, two for a lab course. */
    public static final List<String> THEORY_COMPONENTS = List.of("CA1", "CA2", "CA3", "WCA");
    public static final List<String> LAB_COMPONENTS = List.of("PCA1", "PCA2");
    private static final double THEORY_COMPONENT_MAX = 25.0;
    private static final double LAB_COMPONENT_MAX = 50.0;

    private final CourseRepository courses;
    private final StudentRepository students;
    private final FacultyRepository faculty;
    private final EnrollmentRepository enrollments;
    private final AttendanceRepository attendance;
    private final MarkRepository marks;
    private final UserRepository users;
    private final HostelAllocationRepository hostelAllocations;
    private final CanteenOrderRepository canteenOrders;
    private final TransportAllocationRepository transportAllocations;
    private final FeedbackRepository feedback;
    private final AssignmentRepository assignments;
    private final AssignmentSubmissionRepository assignmentSubmissions;
    private final ExamRepository exams;
    private final PasswordEncoder passwordEncoder;

    public AcademicService(CourseRepository courses, StudentRepository students, FacultyRepository faculty,
                           EnrollmentRepository enrollments, AttendanceRepository attendance, MarkRepository marks,
                           UserRepository users, HostelAllocationRepository hostelAllocations,
                           CanteenOrderRepository canteenOrders,
                           TransportAllocationRepository transportAllocations, FeedbackRepository feedback,
                           AssignmentRepository assignments, AssignmentSubmissionRepository assignmentSubmissions,
                           ExamRepository exams, PasswordEncoder passwordEncoder) {
        this.courses = courses;
        this.students = students;
        this.faculty = faculty;
        this.enrollments = enrollments;
        this.attendance = attendance;
        this.marks = marks;
        this.users = users;
        this.hostelAllocations = hostelAllocations;
        this.canteenOrders = canteenOrders;
        this.transportAllocations = transportAllocations;
        this.feedback = feedback;
        this.assignments = assignments;
        this.assignmentSubmissions = assignmentSubmissions;
        this.exams = exams;
        this.passwordEncoder = passwordEncoder;
    }

    // ------------------------------------------------------------------ courses

    @Transactional(readOnly = true)
    public List<Course> listCourses(Integer semester) {
        return semester == null ? courses.findAll() : courses.findBySemester(semester);
    }

    @Transactional(readOnly = true)
    public Course getCourse(Long id) {
        return courses.findById(id).orElseThrow(() -> new NotFoundException("Course " + id + " was not found"));
    }

    @Transactional
    public Course createCourse(CourseRequest request) {
        validateCourse(request, null);
        Course course = new Course();
        apply(course, request);
        return courses.save(course);
    }

    @Transactional
    public Course updateCourse(Long id, CourseRequest request) {
        Course course = getCourse(id);
        validateCourse(request, id);
        apply(course, request);
        return courses.save(course);
    }

    @Transactional
    public void deleteCourse(Long id) {
        Course course = getCourse(id);
        if (enrollments.countByCourseId(id) > 0) {
            throw new ConflictException("Students are still enrolled in this course; unenroll them first");
        }
        // The assignments of the subject go with it.
        List<Long> assignmentIds = assignments.findByCourseId(id).stream()
                .map(Assignment::getId)
                .toList();
        if (!assignmentIds.isEmpty()) {
            assignmentSubmissions.deleteByAssignmentIdIn(assignmentIds);
        }
        assignments.deleteByCourseId(id);
        // The examination timetable entries of the subject go with it.
        exams.deleteByCourseId(id);
        courses.delete(course);
    }

    @Transactional
    public Enrollment enroll(Long courseId, Long studentId) {
        getCourse(courseId);
        getStudent(studentId);
        if (enrollments.existsByStudentIdAndCourseId(studentId, courseId)) {
            throw new ConflictException("Student is already enrolled in this course");
        }
        Enrollment enrollment = new Enrollment();
        enrollment.setCourseId(courseId);
        enrollment.setStudentId(studentId);
        return enrollments.save(enrollment);
    }

    @Transactional
    public void unenroll(Long courseId, Long studentId) {
        Enrollment enrollment = enrollments.findByStudentIdAndCourseId(studentId, courseId)
                .orElseThrow(() -> new NotFoundException("This student is not enrolled in the course"));
        enrollments.delete(enrollment);
    }

    @Transactional(readOnly = true)
    public List<Student> courseStudents(Long courseId) {
        getCourse(courseId);
        return enrollments.findByCourseId(courseId).stream()
                .map(enrollment -> students.findById(enrollment.getStudentId()).orElse(null))
                .filter(Objects::nonNull)
                .toList();
    }

    /** One row per enrollment, with the student and the course names filled in. */
    @Transactional(readOnly = true)
    public List<EnrollmentView> listEnrollments() {
        return toViews(enrollments.findAll());
    }

    /** The subjects one student is enrolled in, for the student portal. */
    @Transactional(readOnly = true)
    public List<EnrollmentView> listEnrollmentsForStudent(Long studentId) {
        return toViews(enrollments.findByStudentId(studentId));
    }

    private List<EnrollmentView> toViews(List<Enrollment> all) {
        Map<Long, Student> studentById = students.findAllById(all.stream()
                        .map(Enrollment::getStudentId).collect(Collectors.toSet()))
                .stream().collect(Collectors.toMap(Student::getId, student -> student));
        Map<Long, Course> courseById = courses.findAllById(all.stream()
                        .map(Enrollment::getCourseId).collect(Collectors.toSet()))
                .stream().collect(Collectors.toMap(Course::getId, course -> course));

        return all.stream().map(enrollment -> {
            Student student = studentById.get(enrollment.getStudentId());
            Course course = courseById.get(enrollment.getCourseId());
            return new EnrollmentView(
                    enrollment.getId(),
                    enrollment.getStudentId(),
                    student == null ? "Unknown student" : student.getFullName(),
                    student == null ? null : student.getRollNo(),
                    student == null ? null : student.getSemester(),
                    enrollment.getCourseId(),
                    course == null ? null : course.getFacultyId(),
                    course == null ? null : course.getCode(),
                    course == null ? null : course.getName(),
                    course != null && Boolean.TRUE.equals(course.getLab()),
                    hasTheory(course),
                    course == null ? null : course.getSemester(),
                    enrollment.getEnrolledAt());
        }).toList();
    }

    private void validateCourse(CourseRequest request, Long existingId) {
        if (request == null) {
            throw new BadRequestException("A course payload is required");
        }
        if (isBlank(request.code()) || isBlank(request.name())) {
            throw new BadRequestException("Course code and name are required");
        }
        courses.findByCode(request.code().trim()).ifPresent(existing -> {
            if (!Objects.equals(existing.getId(), existingId)) {
                throw new ConflictException("A course with code " + request.code() + " already exists");
            }
        });
        if (request.semester() != null && (request.semester() < 1 || request.semester() > 12)) {
            throw new BadRequestException("Semester must be between 1 and 12");
        }
        if (request.credits() != null && (request.credits() < 1 || request.credits() > 10)) {
            throw new BadRequestException("Credits must be between 1 and 10");
        }
        if (Boolean.FALSE.equals(request.theory()) && !Boolean.TRUE.equals(request.lab())) {
            throw new BadRequestException("Choose theory, lab or both for the course type");
        }
    }

    private void apply(Course course, CourseRequest request) {
        course.setCode(request.code().trim());
        course.setName(request.name().trim());
        course.setFacultyId(request.facultyId());
        course.setSemester(request.semester() == null ? 1 : request.semester());
        course.setCredits(request.credits() == null ? 3 : request.credits());
        course.setDepartment(request.department());
        boolean lab = Boolean.TRUE.equals(request.lab());
        // Older screens send only the lab flag: such a course is theory when it is not a lab.
        Boolean theory = request.theory() == null ? !lab : request.theory();
        course.setLab(lab);
        course.setTheory(theory);
    }

    // ----------------------------------------------------------------- students

    @Transactional(readOnly = true)
    public List<Student> listStudents(Integer semester) {
        return semester == null ? students.findAll() : students.findBySemester(semester);
    }

    @Transactional(readOnly = true)
    public Student getStudent(Long id) {
        return students.findById(id).orElseThrow(() -> new NotFoundException("Student " + id + " was not found"));
    }

    @Transactional(readOnly = true)
    public Student studentForUser(User user) {
        return students.findByUserId(user.getId())
                .orElseThrow(() -> new NotFoundException("No student record is linked to this account"));
    }

    @Transactional
    public Student createStudent(StudentRequest request) {
        validateStudent(request, null);
        Student student = new Student();
        apply(student, request);
        student.setUserId(createStudentAccount(request));
        return students.save(student);
    }

    /**
     * Every student record gets its own STUDENT login, so the student can sign in
     * and land on their personal (read-only) portal.
     */
    private Long createStudentAccount(StudentRequest request) {
        String email = AuthService.normalize(request.email());
        if (request.password() == null || request.password().length() < 6) {
            throw new BadRequestException("A password of at least 6 characters is required so the student can sign in");
        }
        if (users.existsByEmail(email)) {
            throw new ConflictException("A user account with email " + email + " already exists");
        }
        User user = new User();
        user.setEmail(email);
        user.setFullName(request.fullName().trim());
        user.setPasswordHash(passwordEncoder.encode(request.password()));
        user.setRole(Role.STUDENT);
        return users.save(user).getId();
    }

    @Transactional
    public Student updateStudent(Long id, StudentRequest request) {
        Student student = getStudent(id);
        validateStudent(request, id);
        apply(student, request);
        syncStudentAccount(student, request);
        return students.save(student);
    }

    /** Keeps the linked login in step with the student record's name and email. */
    private void syncStudentAccount(Student student, StudentRequest request) {
        if (student.getUserId() == null) {
            return;
        }
        users.findById(student.getUserId()).ifPresent(user -> {
            String email = AuthService.normalize(request.email());
            if (!email.equals(user.getEmail())) {
                if (users.existsByEmail(email)) {
                    throw new ConflictException("A user account with email " + email + " already exists");
                }
                user.setEmail(email);
            }
            user.setFullName(request.fullName().trim());
            users.save(user);
        });
    }

    @Transactional
    public void deleteStudent(Long id) {
        Student student = getStudent(id);
        if (enrollments.countByStudentId(id) > 0) {
            throw new ConflictException("Remove the student's enrollments before deleting the record");
        }
        // A deleted student keeps no hostel bed, no bus seat, no canteen order, no feedback and no assignment work.
        hostelAllocations.findByStudentId(id).ifPresent(hostelAllocations::delete);
        transportAllocations.deleteByStudentId(id);
        canteenOrders.deleteByStudentId(id);
        feedback.deleteByStudentId(id);
        assignmentSubmissions.deleteByStudentId(id);
        students.delete(student);
        if (student.getUserId() != null) {
            users.findById(student.getUserId())
                    .filter(user -> user.getRole() == Role.STUDENT)
                    .ifPresent(users::delete);
        }
    }

    private void validateStudent(StudentRequest request, Long existingId) {
        if (request == null || isBlank(request.rollNo()) || isBlank(request.fullName())) {
            throw new BadRequestException("Roll number and full name are required");
        }
        if (isBlank(request.email())) {
            throw new BadRequestException("An email is required so the student can sign in");
        }
        // The admin writes the section and the year, so the section gets its room and its lab.
        if (isBlank(request.section())) {
            throw new BadRequestException("A section is required, for example A");
        }
        if (request.section().trim().length() > 20) {
            throw new BadRequestException("Keep the section under 20 characters");
        }
        if (request.year() == null || request.year() < 1 || request.year() > 6) {
            throw new BadRequestException("The year of study must be between 1 and 6");
        }
        students.findByRollNo(request.rollNo().trim()).ifPresent(existing -> {
            if (!Objects.equals(existing.getId(), existingId)) {
                throw new ConflictException("A student with roll number " + request.rollNo() + " already exists");
            }
        });
        if (request.courseId() != null) {
            getCourse(request.courseId());
        }
    }

    private void apply(Student student, StudentRequest request) {
        student.setRollNo(request.rollNo().trim());
        student.setFullName(request.fullName().trim());
        student.setEmail(AuthService.normalize(request.email()));
        if (request.userId() != null) {
            student.setUserId(request.userId());
        }
        student.setCourseId(request.courseId());
        student.setSemester(request.semester() == null ? 1 : request.semester());
        student.setSection(request.section() == null ? null : request.section().trim().toUpperCase(Locale.ROOT));
        student.setYear(request.year());
        student.setDepartment(request.department());
    }

    // ------------------------------------------------------------------ faculty

    @Transactional(readOnly = true)
    public List<Faculty> listFaculty() {
        List<Faculty> found = faculty.findAll();
        found.forEach(member -> member.setEmail(memberEmail(member.getUserId())));
        return found;
    }

    private String memberEmail(Long userId) {
        return userId == null ? null : users.findById(userId).map(User::getEmail).orElse(null);
    }

    @Transactional
    public Faculty createFaculty(FacultyRequest request) {
        if (request == null || isBlank(request.empId()) || isBlank(request.fullName())) {
            throw new BadRequestException("Employee id and full name are required");
        }
        if (faculty.existsByEmpId(request.empId().trim())) {
            throw new ConflictException("A faculty member with this employee id already exists");
        }
        Faculty member = new Faculty();
        member.setEmpId(request.empId().trim());
        member.setFullName(request.fullName().trim());
        member.setUserId(request.userId());
        member.setDepartment(request.department());
        member.setDesignation(request.designation());
        // A new faculty record normally gets its own FACULTY login.
        if (!isBlank(request.email())) {
            member.setUserId(createFacultyAccount(request));
            member.setEmail(AuthService.normalize(request.email()));
        }
        return faculty.save(member);
    }

    /** Every faculty record can get its own FACULTY login, so the teacher can sign in. */
    private Long createFacultyAccount(FacultyRequest request) {
        String email = AuthService.normalize(request.email());
        if (request.password() == null || request.password().length() < 6) {
            throw new BadRequestException("A password of at least 6 characters is required so the faculty member can sign in");
        }
        if (users.existsByEmail(email)) {
            throw new ConflictException("A user account with email " + email + " already exists");
        }
        User user = new User();
        user.setEmail(email);
        user.setFullName(request.fullName().trim());
        user.setPasswordHash(passwordEncoder.encode(request.password()));
        user.setRole(Role.FACULTY);
        return users.save(user).getId();
    }

    // --------------------------------------------------------------- attendance

    @Transactional
    public List<Attendance> markAttendance(List<AttendanceEntry> entries, User marker) {
        if (entries == null || entries.isEmpty()) {
            throw new BadRequestException("At least one attendance entry is required");
        }
        List<Attendance> saved = new ArrayList<>();
        for (AttendanceEntry entry : entries) {
            if (entry == null || entry.studentId() == null || entry.courseId() == null
                    || entry.date() == null || entry.status() == null) {
                throw new BadRequestException("Each entry needs studentId, courseId, date and status");
            }
            getStudent(entry.studentId());
            getCourse(entry.courseId());
            Attendance record = attendance
                    .findByStudentIdAndCourseIdAndDate(entry.studentId(), entry.courseId(), entry.date())
                    .orElseGet(Attendance::new);
            record.setStudentId(entry.studentId());
            record.setCourseId(entry.courseId());
            record.setDate(entry.date());
            record.setStatus(entry.status());
            record.setRemarks(entry.remarks());
            record.setMarkedById(marker == null ? null : marker.getId());
            saved.add(attendance.save(record));
        }
        return saved;
    }

    @Transactional(readOnly = true)
    public List<Attendance> attendanceRecords(Long studentId, Long courseId, LocalDate from, LocalDate to) {
        List<Attendance> records;
        if (studentId != null && courseId != null) {
            records = attendance.findByStudentIdAndCourseId(studentId, courseId);
        } else if (studentId != null) {
            records = from != null && to != null
                    ? attendance.findByStudentIdAndDateBetween(studentId, from, to)
                    : attendance.findByStudentId(studentId);
        } else if (courseId != null && from != null) {
            records = attendance.findByCourseIdAndDate(courseId, from);
        } else {
            records = attendance.findAll();
        }
        return records.stream()
                .filter(record -> studentId == null || studentId.equals(record.getStudentId()))
                .filter(record -> courseId == null || courseId.equals(record.getCourseId()))
                .filter(record -> from == null || !record.getDate().isBefore(from))
                .filter(record -> to == null || !record.getDate().isAfter(to))
                .toList();
    }

    @Transactional(readOnly = true)
    public StudentReport.AttendanceSummary attendanceSummary(Long studentId, Long courseId) {
        getStudent(studentId);
        return summarise(attendanceRecords(studentId, courseId, null, null));
    }

    private StudentReport.AttendanceSummary summarise(List<Attendance> records) {
        long present = records.stream().filter(r -> r.getStatus() == AttendanceStatus.PRESENT).count();
        long late = records.stream().filter(r -> r.getStatus() == AttendanceStatus.LATE).count();
        long absent = records.stream().filter(r -> r.getStatus() == AttendanceStatus.ABSENT).count();
        long total = records.size();
        double percentage = total == 0 ? 0 : round((present + late) * 100.0 / total);
        return new StudentReport.AttendanceSummary(present, late, absent, total, percentage);
    }

    // -------------------------------------------------------------------- marks

    @Transactional
    public Mark addMark(MarkRequest request, User recorder) {
        if (request == null || request.studentId() == null || request.courseId() == null) {
            throw new BadRequestException("studentId, courseId, assessmentType and score are required");
        }
        if (isBlank(request.assessmentType())) {
            throw new BadRequestException("assessmentType is required");
        }
        getStudent(request.studentId());
        Course course = getCourse(request.courseId());
        requireCourseTeacher(course, recorder);
        if (!enrollments.existsByStudentIdAndCourseId(request.studentId(), request.courseId())) {
            throw new BadRequestException("This student is not enrolled in " + course.getCode());
        }
        String component = normalizeComponent(request.assessmentType());
        double componentMax = componentMax(course, component);
        double maxScore = request.maxScore() == null ? componentMax : request.maxScore();
        if (maxScore <= 0) {
            throw new BadRequestException("maxScore must be greater than zero");
        }
        if (request.score() == null || request.score() < 0 || request.score() > maxScore) {
            throw new BadRequestException("score must be between 0 and maxScore (" + maxScore + ")");
        }
        // One mark per part: saving the same part again corrects the earlier entry.
        Mark mark = marks.findByStudentIdAndCourseIdAndAssessmentType(request.studentId(), request.courseId(), component)
                .orElseGet(Mark::new);
        mark.setStudentId(request.studentId());
        mark.setCourseId(request.courseId());
        mark.setAssessmentType(component);
        mark.setScore(request.score());
        mark.setMaxScore(maxScore);
        mark.setRecordedById(recorder == null ? null : recorder.getId());
        mark.setRecordedAt(LocalDateTime.now());
        return marks.save(mark);
    }

    private static String normalizeComponent(String raw) {
        return raw.trim().toUpperCase(Locale.ROOT).replace(" ", "").replace("-", "");
    }

    /** Checks the part against the course type and returns its maximum score. */
    private static double componentMax(Course course, String component) {
        List<String> allowed = componentsFor(course);
        if (!allowed.contains(component)) {
            throw new BadRequestException("Use " + String.join(", ", allowed) + " as the assessment for course "
                    + course.getCode());
        }
        return THEORY_COMPONENTS.contains(component) ? THEORY_COMPONENT_MAX : LAB_COMPONENT_MAX;
    }

    /** A course can have theory parts, lab parts, or both. */
    public static boolean hasTheory(Course course) {
        if (course == null) {
            return false;
        }
        return course.getTheory() == null ? !Boolean.TRUE.equals(course.getLab()) : course.getTheory();
    }

    public static boolean hasLab(Course course) {
        return course != null && Boolean.TRUE.equals(course.getLab());
    }

    /** Every mark part this course allows, in the order the screens show them. */
    public static List<String> componentsFor(Course course) {
        List<String> parts = new ArrayList<>();
        if (hasTheory(course)) {
            parts.addAll(THEORY_COMPONENTS);
        }
        if (hasLab(course)) {
            parts.addAll(LAB_COMPONENTS);
        }
        return parts;
    }

    /**
     * An ADMIN may record marks for any course. A FACULTY user may record marks only
     * for the course allotted to them in courses.faculty_id.
     */
    private void requireCourseTeacher(Course course, User recorder) {
        if (recorder == null || recorder.getRole() == Role.ADMIN) {
            return;
        }
        Faculty member = faculty.findByUserId(recorder.getId())
                .orElseThrow(() -> new ForbiddenException("No faculty record is linked to this account"));
        if (course.getFacultyId() == null || !course.getFacultyId().equals(member.getId())) {
            throw new ForbiddenException("Only the faculty allotted to " + course.getCode()
                    + " can add marks for this course");
        }
    }

    @Transactional(readOnly = true)
    public List<Mark> listMarks(Long studentId, Long courseId) {
        if (studentId != null && courseId != null) {
            return marks.findByStudentIdAndCourseId(studentId, courseId);
        }
        if (studentId != null) {
            return marks.findByStudentId(studentId);
        }
        if (courseId != null) {
            return marks.findByCourseId(courseId);
        }
        return marks.findAll();
    }

    @Transactional
    public void deleteMark(Long id) {
        Mark mark = marks.findById(id).orElseThrow(() -> new NotFoundException("Mark " + id + " was not found"));
        marks.delete(mark);
    }

    // ------------------------------------------------------------------- report

    @Transactional(readOnly = true)
    public StudentReport studentReport(Long studentId, Integer semester) {
        Student student = getStudent(studentId);
        Set<Long> courseIds = new LinkedHashSet<>();
        enrollments.findByStudentId(studentId).forEach(enrollment -> courseIds.add(enrollment.getCourseId()));
        List<Mark> studentMarks = marks.findByStudentId(studentId);
        studentMarks.forEach(mark -> courseIds.add(mark.getCourseId()));

        Map<Long, List<Mark>> byCourse = studentMarks.stream()
                .collect(Collectors.groupingBy(Mark::getCourseId));

        List<StudentReport.CoursePerformance> rows = new ArrayList<>();
        double total = 0;
        int graded = 0;
        for (Long courseId : courseIds) {
            Course course = courses.findById(courseId).orElse(null);
            if (course == null) {
                continue;
            }
            if (semester != null && !semester.equals(course.getSemester())) {
                continue;
            }
            List<Mark> courseMarks = byCourse.getOrDefault(courseId, List.of());
            Double average = courseMarks.isEmpty() ? null : round(courseMarks.stream()
                    .mapToDouble(mark -> mark.getScore() / mark.getMaxScore() * 100)
                    .average()
                    .orElse(0));
            if (average != null) {
                total += average;
                graded++;
            }
            rows.add(new StudentReport.CoursePerformance(courseId, course.getCode(), course.getName(),
                    course.getCredits(), average, courseMarks.size(), average == null ? "-" : grade(average)));
        }

        double overall = graded == 0 ? 0 : round(total / graded);
        StudentReport.AttendanceSummary attendanceSummary = summarise(attendanceRecords(studentId, null, null, null));
        return new StudentReport(student.getId(), student.getRollNo(), student.getFullName(), student.getDepartment(),
                semester == null ? student.getSemester() : semester, rows, attendanceSummary, overall,
                graded == 0 ? "-" : grade(overall));
    }

    public static String grade(double percentage) {
        if (percentage >= 90) {
            return "A+";
        }
        if (percentage >= 80) {
            return "A";
        }
        if (percentage >= 70) {
            return "B";
        }
        if (percentage >= 60) {
            return "C";
        }
        if (percentage >= 50) {
            return "D";
        }
        return "F";
    }

    private static double round(double value) {
        return Math.round(value * 10.0) / 10.0;
    }

    private static boolean isBlank(String value) {
        return value == null || value.isBlank();
    }

    // -------------------------------------------------------------- payloads

    public record CourseRequest(String name, String code, Long facultyId, Integer semester, Integer credits,
                                String department, Boolean lab, Boolean theory) {
    }

    public record StudentRequest(String rollNo, String fullName, String email, String password, Long userId,
                                 Long courseId, Integer semester, String department, String section, Integer year) {
    }

    public record FacultyRequest(String empId, String fullName, Long userId, String department, String designation,
                                 String email, String password) {
    }

    public record AttendanceEntry(Long studentId, Long courseId, LocalDate date, AttendanceStatus status,
                                  String remarks) {
    }

    public record MarkRequest(Long studentId, Long courseId, String assessmentType, Double score, Double maxScore) {
    }

    public record EnrollmentRequest(Long studentId) {
    }

    public record EnrollmentView(Long id, Long studentId, String studentName, String rollNo, Integer studentSemester,
                                 Long courseId, Long facultyId, String courseCode, String courseName, boolean lab,
                                 boolean theory, Integer courseSemester, LocalDateTime enrolledAt) {
    }
}
