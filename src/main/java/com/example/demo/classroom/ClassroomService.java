package com.example.demo.classroom;

import com.example.demo.academic.Student;
import com.example.demo.academic.StudentRepository;
import com.example.demo.common.BadRequestException;
import com.example.demo.common.ConflictException;
import com.example.demo.common.NotFoundException;
import com.example.demo.user.User;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.TreeSet;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Classrooms and labs of the campus, and the room that each section uses.
 * A section is the section letter plus the year of study, so section A of year 2
 * gets one classroom and one lab.
 */
@Service
public class ClassroomService {

    private static final int MAX_NUMBER = 40;
    private static final int MAX_BUILDING = 120;
    private static final int MAX_SECTION = 20;

    private final ClassroomRepository rooms;
    private final SectionRoomRepository sectionRooms;
    private final StudentRepository students;

    public ClassroomService(ClassroomRepository rooms, SectionRoomRepository sectionRooms,
                            StudentRepository students) {
        this.rooms = rooms;
        this.sectionRooms = sectionRooms;
        this.students = students;
    }

    // -------------------------------------------------------------------- rooms

    @Transactional(readOnly = true)
    public List<RoomView> listRooms() {
        Map<Long, Long> usedBySections = sectionRooms.findAll().stream()
                .collect(Collectors.groupingBy(SectionRoom::getRoomId, Collectors.counting()));

        return rooms.findAllByOrderByKindAscNumberAsc().stream()
                .map(room -> new RoomView(room.getId(), room.getNumber(), room.getBuilding(),
                        room.getKind(), room.getCapacity(), room.isActive(),
                        (int) (long) usedBySections.getOrDefault(room.getId(), 0L)))
                .toList();
    }

    @Transactional
    public Classroom createRoom(RoomRequest request) {
        validateRoom(request, null);
        Classroom room = new Classroom();
        apply(room, request);
        return rooms.save(room);
    }

    @Transactional
    public Classroom updateRoom(Long id, RoomRequest request) {
        Classroom room = getRoom(id);
        validateRoom(request, id);
        apply(room, request);
        return rooms.save(room);
    }

    @Transactional
    public void deleteRoom(Long id) {
        Classroom room = getRoom(id);
        if (sectionRooms.countByRoomId(id) > 0) {
            throw new ConflictException("A section still uses this room; change the section allotment first");
        }
        rooms.delete(room);
    }

    private Classroom getRoom(Long id) {
        return rooms.findById(id).orElseThrow(() -> new NotFoundException("Room " + id + " was not found"));
    }

    private void validateRoom(RoomRequest request, Long existingId) {
        if (request == null || isBlank(request.number())) {
            throw new BadRequestException("A room number is required");
        }
        if (request.number().trim().length() > MAX_NUMBER) {
            throw new BadRequestException("Keep the room number under " + MAX_NUMBER + " characters");
        }
        if (request.building() != null && request.building().trim().length() > MAX_BUILDING) {
            throw new BadRequestException("Keep the building name under " + MAX_BUILDING + " characters");
        }
        rooms.findByNumberIgnoreCase(request.number().trim()).ifPresent(existing -> {
            if (!Objects.equals(existing.getId(), existingId)) {
                throw new ConflictException("A room with number " + request.number() + " already exists");
            }
        });
        if (request.capacity() != null && (request.capacity() < 1 || request.capacity() > 500)) {
            throw new BadRequestException("The capacity must be between 1 and 500");
        }
    }

    private void apply(Classroom room, RoomRequest request) {
        room.setNumber(request.number().trim());
        room.setBuilding(trimToNull(request.building()));
        room.setKind(request.kind() == null ? RoomKind.CLASSROOM : request.kind());
        room.setCapacity(request.capacity() == null ? 60 : request.capacity());
        room.setActive(request.active() == null || request.active());
    }

    // ----------------------------------------------------------------- sections

    /** One row for each section of the college, with its classroom, its lab and its students. */
    @Transactional(readOnly = true)
    public List<SectionView> listSections() {
        Map<String, Long> studentsBySection = new HashMap<>();
        for (Student student : students.findAll()) {
            if (isBlank(student.getSection()) || student.getYear() == null) {
                continue;
            }
            studentsBySection.merge(key(student.getSection(), student.getYear()), 1L, Long::sum);
        }

        Map<Long, Classroom> roomById = rooms.findAll().stream()
                .collect(Collectors.toMap(Classroom::getId, Function.identity()));
        Map<String, Classroom> classroomBySection = new HashMap<>();
        Map<String, Classroom> labBySection = new HashMap<>();
        for (SectionRoom allotment : sectionRooms.findAll()) {
            Classroom room = roomById.get(allotment.getRoomId());
            if (room == null) {
                continue;
            }
            String sectionKey = key(allotment.getSection(), allotment.getYear());
            if (allotment.getKind() == RoomKind.LAB) {
                labBySection.put(sectionKey, room);
            } else {
                classroomBySection.put(sectionKey, room);
            }
        }

        Set<String> keys = new TreeSet<>(studentsBySection.keySet());
        keys.addAll(classroomBySection.keySet());
        keys.addAll(labBySection.keySet());

        return keys.stream().map(sectionKey -> {
            Classroom classroom = classroomBySection.get(sectionKey);
            Classroom lab = labBySection.get(sectionKey);
            return new SectionView(
                    sectionOf(sectionKey), yearOf(sectionKey),
                    (int) (long) studentsBySection.getOrDefault(sectionKey, 0L),
                    classroom == null ? null : classroom.getId(),
                    classroom == null ? null : classroom.getNumber(),
                    classroom == null ? null : classroom.getBuilding(),
                    lab == null ? null : lab.getId(),
                    lab == null ? null : lab.getNumber(),
                    lab == null ? null : lab.getBuilding());
        }).toList();
    }

    /** Gives the section its classroom and its lab. An empty room clears that slot. */
    @Transactional
    public List<SectionView> allotSection(SectionRequest request) {
        if (request == null || isBlank(request.section())) {
            throw new BadRequestException("A section is required, for example A");
        }
        String section = normalizeSection(request.section());
        if (section.length() > MAX_SECTION) {
            throw new BadRequestException("Keep the section under " + MAX_SECTION + " characters");
        }
        Integer year = request.year();
        if (year == null || year < 1 || year > 6) {
            throw new BadRequestException("The year of study must be between 1 and 6");
        }

        allot(section, year, RoomKind.CLASSROOM, request.classroomId());
        allot(section, year, RoomKind.LAB, request.labId());
        return listSections();
    }

    private void allot(String section, Integer year, RoomKind kind, Long roomId) {
        Optional<SectionRoom> existing = sectionRooms.findBySectionAndYearAndKind(section, year, kind);
        if (roomId == null) {
            existing.ifPresent(sectionRooms::delete);
            return;
        }

        Classroom room = getRoom(roomId);
        if (room.getKind() != kind) {
            throw new BadRequestException(kind == RoomKind.LAB
                    ? "Pick a lab for the lab slot"
                    : "Pick a classroom for the classroom slot");
        }

        SectionRoom allotment = existing.orElseGet(SectionRoom::new);
        if (allotment.getId() == null) {
            allotment.setSection(section);
            allotment.setYear(year);
            allotment.setKind(kind);
            allotment.setAllottedAt(LocalDateTime.now());
        }
        allotment.setRoomId(room.getId());
        sectionRooms.save(allotment);
    }

    // ----------------------------------------------------------------- student

    /** The section, the classroom and the lab of the signed-in student. */
    @Transactional(readOnly = true)
    public MyClassView myClass(User user) {
        Student student = students.findByUserId(user.getId())
                .orElseThrow(() -> new NotFoundException("No student record is linked to this account"));
        if (isBlank(student.getSection()) || student.getYear() == null) {
            return new MyClassView(false, student.getSection(), student.getYear(), null, null, null, null);
        }

        String section = normalizeSection(student.getSection());
        Map<RoomKind, Classroom> byKind = new HashMap<>();
        for (SectionRoom allotment : sectionRooms.findBySectionAndYear(section, student.getYear())) {
            rooms.findById(allotment.getRoomId())
                    .ifPresent(room -> byKind.put(allotment.getKind(), room));
        }
        Classroom classroom = byKind.get(RoomKind.CLASSROOM);
        Classroom lab = byKind.get(RoomKind.LAB);

        return new MyClassView(true, section, student.getYear(),
                classroom == null ? null : classroom.getNumber(),
                classroom == null ? null : classroom.getBuilding(),
                lab == null ? null : lab.getNumber(),
                lab == null ? null : lab.getBuilding());
    }

    // ------------------------------------------------------------------ helpers

    private static String normalizeSection(String value) {
        return value.trim().toUpperCase(Locale.ROOT);
    }

    private static String key(String section, Integer year) {
        return normalizeSection(section) + "|" + String.format("%02d", year);
    }

    private static String sectionOf(String key) {
        return key.substring(0, key.lastIndexOf('|'));
    }

    private static int yearOf(String key) {
        return Integer.parseInt(key.substring(key.lastIndexOf('|') + 1));
    }

    private static String trimToNull(String value) {
        return isBlank(value) ? null : value.trim();
    }

    private static boolean isBlank(String value) {
        return value == null || value.isBlank();
    }

    // -------------------------------------------------------------------- views

    public record RoomView(Long id, String number, String building, RoomKind kind, Integer capacity,
                           boolean active, int sections) {
    }

    public record SectionView(String section, Integer year, int students, Long classroomId, String classroom,
                              String classroomBuilding, Long labId, String lab, String labBuilding) {
    }

    public record MyClassView(boolean allotted, String section, Integer year, String classroom,
                              String classroomBuilding, String lab, String labBuilding) {
    }

    public record RoomRequest(String number, String building, RoomKind kind, Integer capacity, Boolean active) {
    }

    public record SectionRequest(String section, Integer year, Long classroomId, Long labId) {
    }
}
