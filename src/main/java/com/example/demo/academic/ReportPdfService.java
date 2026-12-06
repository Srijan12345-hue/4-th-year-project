package com.example.demo.academic;

import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

/**
 * Builds a one-document PDF report with plain PDF syntax so the project does not
 * need a PDF library. Layout: fixed-width text lines on A4 pages.
 */
@Service
public class ReportPdfService {

    private static final int PAGE_WIDTH = 595;
    private static final int PAGE_HEIGHT = 842;
    private static final int LINES_PER_PAGE = 42;
    private static final int MAX_LINE_LENGTH = 88;
    private static final DateTimeFormatter GENERATED_FORMAT = DateTimeFormatter.ofPattern("dd MMM yyyy HH:mm");

    public byte[] render(StudentReport report) {
        String title = "SMART CAMPUS MANAGEMENT & ANALYTICS HUB";
        String subtitle = "Semester Performance & Attendance Report";

        List<String> body = new ArrayList<>();
        body.add("Student     : " + safe(report.fullName()) + " (" + safe(report.rollNo()) + ")");
        body.add("Department  : " + safe(report.department()));
        body.add("Semester    : " + (report.semester() == null ? "-" : report.semester()));
        body.add("Generated   : " + LocalDateTime.now().format(GENERATED_FORMAT));
        body.add(separator());
        body.add("COURSE PERFORMANCE");
        body.add(String.format("%-10s %-32s %8s %7s %6s", "CODE", "COURSE", "AVG %", "GRADE", "EXAMS"));
        body.add(separator());

        if (report.courses().isEmpty()) {
            body.add("No graded courses found for this semester.");
        } else {
            for (StudentReport.CoursePerformance course : report.courses()) {
                body.add(String.format("%-10s %-32s %8s %7s %6d",
                        truncate(safe(course.courseCode()), 10),
                        truncate(safe(course.courseName()), 32),
                        course.averagePercentage() == null ? "-" : String.format("%.1f", course.averagePercentage()),
                        safe(course.grade()),
                        course.assessments()));
            }
        }

        body.add(separator());
        body.add(String.format("OVERALL AVERAGE: %.1f%%    OVERALL GRADE: %s",
                report.overallPercentage(), safe(report.overallGrade())));
        body.add("");
        body.add("ATTENDANCE");
        body.add(separator());
        StudentReport.AttendanceSummary attendance = report.attendance();
        body.add(String.format("Present: %d    Late: %d    Absent: %d    Total classes: %d",
                attendance.present(), attendance.late(), attendance.absent(), attendance.total()));
        body.add(String.format("Attendance percentage: %.1f%%", attendance.percentage()));
        body.add("");
        body.add("Generated automatically by the Smart Campus Management & Analytics Hub.");

        return buildPdf(title, subtitle, body);
    }

    private byte[] buildPdf(String title, String subtitle, List<String> lines) {
        int pageCount = Math.max(1, (int) Math.ceil(lines.size() / (double) LINES_PER_PAGE));
        int totalObjects = 4 + pageCount * 2;
        String[] objects = new String[totalObjects + 1];

        objects[1] = "<< /Type /Catalog /Pages 2 0 R >>";
        StringBuilder kids = new StringBuilder();
        for (int page = 0; page < pageCount; page++) {
            kids.append(5 + page * 2).append(" 0 R ");
        }
        objects[2] = "<< /Type /Pages /Kids [" + kids.toString().trim() + "] /Count " + pageCount + " >>";
        objects[3] = "<< /Type /Font /Subtype /Type1 /BaseFont /Helvetica /Encoding /WinAnsiEncoding >>";
        objects[4] = "<< /Type /Font /Subtype /Type1 /BaseFont /Helvetica-Bold /Encoding /WinAnsiEncoding >>";

        for (int page = 0; page < pageCount; page++) {
            int from = page * LINES_PER_PAGE;
            int to = Math.min(lines.size(), from + LINES_PER_PAGE);
            List<String> pageLines = lines.subList(from, to);
            int pageObject = 5 + page * 2;
            int contentObject = pageObject + 1;
            String content = contentStream(title, subtitle, pageLines, page + 1, pageCount);
            objects[pageObject] = "<< /Type /Page /Parent 2 0 R /MediaBox [0 0 " + PAGE_WIDTH + " " + PAGE_HEIGHT
                    + "] /Resources << /Font << /F1 3 0 R /F2 4 0 R >> >> /Contents " + contentObject + " 0 R >>";
            objects[contentObject] = "<< /Length " + content.length() + " >>\nstream\n" + content + "\nendstream";
        }

        StringBuilder pdf = new StringBuilder("%PDF-1.4\n");
        int[] offsets = new int[totalObjects + 1];
        for (int number = 1; number <= totalObjects; number++) {
            offsets[number] = pdf.length();
            pdf.append(number).append(" 0 obj\n").append(objects[number]).append("\nendobj\n");
        }
        int xrefOffset = pdf.length();
        pdf.append("xref\n0 ").append(totalObjects + 1).append("\n");
        pdf.append("0000000000 65535 f \n");
        for (int number = 1; number <= totalObjects; number++) {
            pdf.append(String.format("%010d 00000 n \n", offsets[number]));
        }
        pdf.append("trailer\n<< /Size ").append(totalObjects + 1).append(" /Root 1 0 R >>\nstartxref\n")
                .append(xrefOffset).append("\n%%EOF\n");
        return pdf.toString().getBytes(StandardCharsets.US_ASCII);
    }

    private String contentStream(String title, String subtitle, List<String> lines, int page, int pageCount) {
        StringBuilder stream = new StringBuilder();
        stream.append("BT\n/F2 15 Tf\n50 802 Td\n(").append(escape(title)).append(") Tj\nET\n");
        stream.append("BT\n/F1 11 Tf\n50 786 Td\n(").append(escape(subtitle)).append(") Tj\nET\n");
        stream.append("BT\n/F1 10 Tf\n50 760 Td\n14 TL\n");
        for (String line : lines) {
            stream.append("(").append(escape(truncate(line, MAX_LINE_LENGTH))).append(") Tj\nT*\n");
        }
        stream.append("ET\n");
        stream.append("BT\n/F1 8 Tf\n50 30 Td\n(Page ").append(page).append(" of ").append(pageCount)
                .append(") Tj\nET\n");
        return stream.toString();
    }

    private static String separator() {
        return "-".repeat(80);
    }

    private static String safe(String value) {
        return value == null || value.isBlank() ? "-" : value;
    }

    private static String truncate(String value, int max) {
        String ascii = toAscii(value);
        return ascii.length() <= max ? ascii : ascii.substring(0, Math.max(0, max - 3)) + "...";
    }

    private static String toAscii(String value) {
        StringBuilder builder = new StringBuilder(value.length());
        for (char character : value.toCharArray()) {
            if (character == '\r' || character == '\n' || character == '\t') {
                builder.append(' ');
            } else if (character >= 32 && character < 127) {
                builder.append(character);
            } else {
                builder.append('?');
            }
        }
        return builder.toString();
    }

    private static String escape(String value) {
        return toAscii(value).replace("\\", "\\\\").replace("(", "\\(").replace(")", "\\)");
    }
}
