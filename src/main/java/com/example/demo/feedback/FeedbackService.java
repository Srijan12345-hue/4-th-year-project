package com.example.demo.feedback;

import com.example.demo.academic.Student;
import com.example.demo.academic.StudentRepository;
import com.example.demo.common.BadRequestException;
import com.example.demo.common.ForbiddenException;
import com.example.demo.common.NotFoundException;
import com.example.demo.user.Role;
import com.example.demo.user.User;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.TreeMap;
import java.util.function.Function;
import java.util.stream.Collectors;

/** Feedback and star ratings that students send about the institution. */
@Service
public class FeedbackService {

    private static final Set<String> CATEGORIES = Set.of(
            "TEACHING", "FACILITIES", "HOSTEL", "TRANSPORT", "CANTEEN", "LIBRARY", "OTHER");
    private static final int MAX_COMMENT = 1000;

    private final FeedbackRepository feedback;
    private final StudentRepository students;

    public FeedbackService(FeedbackRepository feedback, StudentRepository students) {
        this.feedback = feedback;
        this.students = students;
    }

    /** Saves one feedback entry of the signed-in student. */
    @Transactional
    public FeedbackView submit(User user, FeedbackRequest request) {
        Student student = students.findByUserId(user.getId())
                .orElseThrow(() -> new NotFoundException("No student record is linked to this account"));
        if (request == null || request.rating() == null) {
            throw new BadRequestException("Choose a rating from 1 to 5 stars");
        }
        if (request.rating() < 1 || request.rating() > 5) {
            throw new BadRequestException("The rating must be between 1 and 5 stars");
        }
        String comment = trimToNull(request.comment());
        if (comment != null && comment.length() > MAX_COMMENT) {
            throw new BadRequestException("Keep the message under " + MAX_COMMENT + " characters");
        }

        Feedback entry = new Feedback();
        entry.setStudentId(student.getId());
        entry.setRating(request.rating());
        entry.setCategory(category(request.category()));
        entry.setComment(comment);
        Feedback saved = feedback.save(entry);
        return view(saved, student);
    }

    /** The feedback of the signed-in student, newest first. */
    @Transactional(readOnly = true)
    public List<FeedbackView> myFeedback(User user) {
        Student student = students.findByUserId(user.getId())
                .orElseThrow(() -> new NotFoundException("No student record is linked to this account"));
        return feedback.findByStudentIdOrderByCreatedAtDesc(student.getId()).stream()
                .map(item -> view(item, student))
                .toList();
    }

    /** Every feedback entry, newest first, for the office. */
    @Transactional(readOnly = true)
    public List<FeedbackView> listAll() {
        Map<Long, Student> studentById = students.findAll().stream()
                .collect(Collectors.toMap(Student::getId, Function.identity()));
        return feedback.findAllByOrderByCreatedAtDesc().stream()
                .map(item -> view(item, studentById.get(item.getStudentId())))
                .toList();
    }

    /** The average rating and the count of each star value. */
    @Transactional(readOnly = true)
    public SummaryView summary() {
        List<Feedback> all = feedback.findAll();
        long total = all.size();
        double average = total == 0 ? 0
                : Math.round(all.stream().mapToInt(Feedback::getRating).average().orElse(0) * 100.0) / 100.0;

        Map<String, Long> byCategory = all.stream()
                .collect(Collectors.groupingBy(Feedback::getCategory, TreeMap::new, Collectors.counting()));

        return new SummaryView(average, total,
                count(all, 5), count(all, 4), count(all, 3), count(all, 2), count(all, 1), byCategory);
    }

    /** A student removes only their own entry; an admin removes any entry. */
    @Transactional
    public void delete(User user, Long id) {
        Feedback entry = feedback.findById(id)
                .orElseThrow(() -> new NotFoundException("Feedback " + id + " was not found"));

        if (user.getRole() != Role.ADMIN) {
            Student student = students.findByUserId(user.getId())
                    .orElseThrow(() -> new NotFoundException("No student record is linked to this account"));
            if (!Objects.equals(entry.getStudentId(), student.getId())) {
                throw new ForbiddenException("You can delete only your own feedback");
            }
        }
        feedback.delete(entry);
    }

    private static long count(List<Feedback> all, int rating) {
        return all.stream().filter(item -> Objects.equals(item.getRating(), rating)).count();
    }

    private String category(String value) {
        if (value == null || value.isBlank()) {
            return "OTHER";
        }
        String category = value.trim().toUpperCase(Locale.ROOT);
        if (!CATEGORIES.contains(category)) {
            throw new BadRequestException("Choose a topic from the list");
        }
        return category;
    }

    private static FeedbackView view(Feedback entry, Student student) {
        return new FeedbackView(entry.getId(),
                entry.getStudentId(),
                student == null ? "Unknown student" : student.getFullName(),
                student == null ? null : student.getRollNo(),
                entry.getRating(), entry.getCategory(), entry.getComment(),
                entry.getCreatedAt() == null ? LocalDateTime.now() : entry.getCreatedAt());
    }

    private static String trimToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    public record FeedbackView(Long id, Long studentId, String studentName, String rollNo, int rating,
                               String category, String comment, LocalDateTime createdAt) {
    }

    public record SummaryView(double average, long total, long five, long four, long three, long two, long one,
                              Map<String, Long> byCategory) {
    }

    public record FeedbackRequest(Integer rating, String category, String comment) {
    }
}
