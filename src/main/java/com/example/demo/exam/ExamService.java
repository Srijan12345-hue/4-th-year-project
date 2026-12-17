package com.example.demo.exam;

import com.example.demo.academic.Course;
import com.example.demo.academic.CourseRepository;
import com.example.demo.analytics.AuditLogService;
import com.example.demo.common.BadRequestException;
import com.example.demo.common.NotFoundException;
import com.example.demo.user.User;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/** Examination timetable: the office writes each paper for a course and a class group. */
@Service
public class ExamService {

    private final ExamRepository exams;
    private final CourseRepository courses;
    private final AuditLogService auditLog;

    public ExamService(ExamRepository exams, CourseRepository courses, AuditLogService auditLog) {
        this.exams = exams;
        this.courses = courses;
        this.auditLog = auditLog;
    }

    @Transactional(readOnly = true)
    public List<ExamView> all() {
        return view(exams.findAllByOrderByExamDateAscStartTimeAsc());
    }

    /**
     * The papers of one class group. A paper with no section or no year is for every section or year.
     * A student with no section sees only the papers that are for every class.
     */
    @Transactional(readOnly = true)
    public List<ExamView> forClass(String section, Integer year) {
        String group = section == null ? "" : section.trim();
        List<Exam> matching = exams.findAllByOrderByExamDateAscStartTimeAsc().stream()
                .filter(exam -> exam.getSection() == null || exam.getSection().isBlank()
                        || exam.getSection().equalsIgnoreCase(group))
                .filter(exam -> exam.getYear() == null || exam.getYear().equals(year))
                .toList();
        return view(matching);
    }

    @Transactional(readOnly = true)
    public ExamView get(Long id) {
        return view(List.of(find(id))).getFirst();
    }

    @Transactional
    public ExamView create(ExamRequest request, User author) {
        validate(request);
        Exam exam = new Exam();
        apply(exam, request);
        exam.setCreatedById(author.getId());
        exam.setCreatedByName(author.getFullName());
        Exam saved = exams.save(exam);
        auditLog.record(author, "EXAM_CREATED", "exam",
                "Exam '" + saved.getTitle() + "' added for course " + saved.getCourseId(), "internal");
        return get(saved.getId());
    }

    @Transactional
    public ExamView update(Long id, ExamRequest request, User author) {
        Exam exam = find(id);
        validate(request);
        apply(exam, request);
        Exam saved = exams.save(exam);
        auditLog.record(author, "EXAM_UPDATED", "exam", "Exam '" + saved.getTitle() + "' updated", "internal");
        return get(saved.getId());
    }

    @Transactional
    public void delete(Long id, User author) {
        Exam exam = find(id);
        exams.delete(exam);
        auditLog.record(author, "EXAM_DELETED", "exam", "Exam '" + exam.getTitle() + "' deleted", "internal");
    }

    private Exam find(Long id) {
        return exams.findById(id).orElseThrow(() -> new NotFoundException("Exam " + id + " was not found"));
    }

    private List<ExamView> view(List<Exam> list) {
        Map<Long, Course> courseById = courses.findAll().stream()
                .collect(Collectors.toMap(Course::getId, Function.identity()));
        return list.stream().map(exam -> {
            Course course = courseById.get(exam.getCourseId());
            return new ExamView(exam.getId(), exam.getCourseId(),
                    course == null ? null : course.getCode(),
                    course == null ? null : course.getName(),
                    exam.getTitle(), exam.getExamType(), exam.getExamDate(), exam.getStartTime(),
                    exam.getEndTime(), exam.getVenue(), exam.getSection(), exam.getYear(),
                    exam.getMaxMarks(), exam.getNotes(), exam.getCreatedByName(), exam.getCreatedAt());
        }).toList();
    }

    private void validate(ExamRequest request) {
        if (request == null || request.courseId() == null) {
            throw new BadRequestException("Choose the course of the exam");
        }
        if (!courses.existsById(request.courseId())) {
            throw new NotFoundException("Course " + request.courseId() + " was not found");
        }
        if (request.title() == null || request.title().isBlank()) {
            throw new BadRequestException("An exam title is required");
        }
        if (request.examDate() == null) {
            throw new BadRequestException("The exam date is required");
        }
        if (request.startTime() == null) {
            throw new BadRequestException("The start time is required");
        }
        if (request.endTime() != null && !request.endTime().isAfter(request.startTime())) {
            throw new BadRequestException("The end time must be after the start time");
        }
        if (request.year() != null && (request.year() < 1 || request.year() > 6)) {
            throw new BadRequestException("The year of study must be 1 to 6");
        }
        if (request.maxMarks() != null && (request.maxMarks() < 1 || request.maxMarks() > 1000)) {
            throw new BadRequestException("The maximum marks must be 1 to 1000");
        }
        if (request.notes() != null && request.notes().length() > 500) {
            throw new BadRequestException("The notes must be 500 characters or fewer");
        }
    }

    private void apply(Exam exam, ExamRequest request) {
        exam.setCourseId(request.courseId());
        exam.setTitle(request.title().trim());
        exam.setExamType(request.examType() == null ? ExamType.SEMESTER : request.examType());
        exam.setExamDate(request.examDate());
        exam.setStartTime(request.startTime().withSecond(0).withNano(0));
        exam.setEndTime(request.endTime() == null ? null : request.endTime().withSecond(0).withNano(0));
        exam.setVenue(blankToNull(request.venue()));
        exam.setSection(blankToNull(request.section()) == null ? null : request.section().trim().toUpperCase());
        exam.setYear(request.year());
        exam.setMaxMarks(request.maxMarks());
        exam.setNotes(blankToNull(request.notes()));
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    public record ExamRequest(Long courseId,
                              String title,
                              ExamType examType,
                              LocalDate examDate,
                              LocalTime startTime,
                              LocalTime endTime,
                              String venue,
                              String section,
                              Integer year,
                              Integer maxMarks,
                              String notes) {
    }
}
