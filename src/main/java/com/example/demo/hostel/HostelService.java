package com.example.demo.hostel;

import com.example.demo.academic.Student;
import com.example.demo.academic.StudentRepository;
import com.example.demo.common.BadRequestException;
import com.example.demo.common.ConflictException;
import com.example.demo.common.NotFoundException;
import com.example.demo.user.User;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;

/** Hostels, their rooms, and the bed of each student. */
@Service
public class HostelService {

    private final HostelRepository hostels;
    private final HostelRoomRepository rooms;
    private final HostelAllocationRepository allocations;
    private final StudentRepository students;

    public HostelService(HostelRepository hostels, HostelRoomRepository rooms,
                         HostelAllocationRepository allocations, StudentRepository students) {
        this.hostels = hostels;
        this.rooms = rooms;
        this.allocations = allocations;
        this.students = students;
    }

    // ------------------------------------------------------------------ hostels

    @Transactional(readOnly = true)
    public List<HostelView> listHostels() {
        List<HostelRoom> allRooms = rooms.findAll();
        Map<Long, Long> occupiedByRoom = allocations.findAll().stream()
                .collect(Collectors.groupingBy(HostelAllocation::getRoomId, Collectors.counting()));

        return hostels.findAll().stream().map(hostel -> {
            List<HostelRoom> hostelRooms = allRooms.stream()
                    .filter(room -> Objects.equals(room.getHostelId(), hostel.getId()))
                    .toList();
            int capacity = hostelRooms.stream().mapToInt(room -> orZero(room.getCapacity())).sum();
            int occupied = hostelRooms.stream()
                    .mapToInt(room -> (int) (long) occupiedByRoom.getOrDefault(room.getId(), 0L))
                    .sum();
            return new HostelView(hostel.getId(), hostel.getName(), hostel.getType(),
                    hostel.getWardenName(), hostel.getWardenPhone(),
                    hostelRooms.size(), capacity, occupied);
        }).toList();
    }

    @Transactional
    public Hostel createHostel(HostelRequest request) {
        validateHostel(request, null);
        Hostel hostel = new Hostel();
        apply(hostel, request);
        return hostels.save(hostel);
    }

    @Transactional
    public Hostel updateHostel(Long id, HostelRequest request) {
        Hostel hostel = getHostel(id);
        validateHostel(request, id);
        apply(hostel, request);
        return hostels.save(hostel);
    }

    @Transactional
    public void deleteHostel(Long id) {
        Hostel hostel = getHostel(id);
        if (rooms.countByHostelId(id) > 0) {
            throw new ConflictException("This hostel still has rooms; delete the rooms first");
        }
        hostels.delete(hostel);
    }

    private Hostel getHostel(Long id) {
        return hostels.findById(id).orElseThrow(() -> new NotFoundException("Hostel " + id + " was not found"));
    }

    private void validateHostel(HostelRequest request, Long existingId) {
        if (request == null || isBlank(request.name())) {
            throw new BadRequestException("A hostel name is required");
        }
        hostels.findByNameIgnoreCase(request.name().trim()).ifPresent(existing -> {
            if (!Objects.equals(existing.getId(), existingId)) {
                throw new ConflictException("A hostel named " + request.name() + " already exists");
            }
        });
    }

    private void apply(Hostel hostel, HostelRequest request) {
        hostel.setName(request.name().trim());
        hostel.setType(isBlank(request.type()) ? "COED" : request.type().trim().toUpperCase());
        hostel.setWardenName(request.wardenName());
        hostel.setWardenPhone(request.wardenPhone());
    }

    // -------------------------------------------------------------------- rooms

    @Transactional(readOnly = true)
    public List<RoomView> listRooms() {
        Map<Long, Hostel> hostelById = hostels.findAll().stream()
                .collect(Collectors.toMap(Hostel::getId, Function.identity()));
        Map<Long, Long> occupiedByRoom = allocations.findAll().stream()
                .collect(Collectors.groupingBy(HostelAllocation::getRoomId, Collectors.counting()));

        return rooms.findAllByOrderByHostelIdAscRoomNumberAsc().stream().map(room -> {
            Hostel hostel = hostelById.get(room.getHostelId());
            return new RoomView(room.getId(), room.getHostelId(),
                    hostel == null ? "Unknown hostel" : hostel.getName(),
                    room.getRoomNumber(), room.getFloor(), orZero(room.getCapacity()),
                    (int) (long) occupiedByRoom.getOrDefault(room.getId(), 0L));
        }).toList();
    }

    @Transactional
    public HostelRoom createRoom(RoomRequest request) {
        if (request == null || isBlank(request.roomNumber())) {
            throw new BadRequestException("A room number is required");
        }
        if (request.hostelId() == null) {
            throw new BadRequestException("Choose the hostel of this room");
        }
        Hostel hostel = getHostel(request.hostelId());
        int capacity = request.capacity() == null ? 1 : request.capacity();
        if (capacity < 1 || capacity > 20) {
            throw new BadRequestException("Room capacity must be between 1 and 20");
        }
        rooms.findByHostelIdAndRoomNumberIgnoreCase(hostel.getId(), request.roomNumber().trim())
                .ifPresent(existing -> {
                    throw new ConflictException("Room " + request.roomNumber() + " already exists in " + hostel.getName());
                });

        HostelRoom room = new HostelRoom();
        room.setHostelId(hostel.getId());
        room.setRoomNumber(request.roomNumber().trim());
        room.setFloor(request.floor() == null ? 0 : request.floor());
        room.setCapacity(capacity);
        return rooms.save(room);
    }

    @Transactional
    public void deleteRoom(Long id) {
        HostelRoom room = getRoom(id);
        if (allocations.countByRoomId(id) > 0) {
            throw new ConflictException("Students are still in this room; release them first");
        }
        rooms.delete(room);
    }

    private HostelRoom getRoom(Long id) {
        return rooms.findById(id).orElseThrow(() -> new NotFoundException("Room " + id + " was not found"));
    }

    // -------------------------------------------------------------- allocations

    @Transactional(readOnly = true)
    public List<AllocationView> listAllocations() {
        Map<Long, Student> studentById = students.findAll().stream()
                .collect(Collectors.toMap(Student::getId, Function.identity()));
        Map<Long, HostelRoom> roomById = rooms.findAll().stream()
                .collect(Collectors.toMap(HostelRoom::getId, Function.identity()));
        Map<Long, Hostel> hostelById = hostels.findAll().stream()
                .collect(Collectors.toMap(Hostel::getId, Function.identity()));

        return allocations.findAll().stream().map(allocation -> {
            Student student = studentById.get(allocation.getStudentId());
            HostelRoom room = roomById.get(allocation.getRoomId());
            Hostel hostel = room == null ? null : hostelById.get(room.getHostelId());
            return new AllocationView(
                    allocation.getId(),
                    allocation.getStudentId(),
                    student == null ? "Unknown student" : student.getFullName(),
                    student == null ? null : student.getRollNo(),
                    allocation.getRoomId(),
                    hostel == null ? null : hostel.getId(),
                    hostel == null ? "Unknown hostel" : hostel.getName(),
                    room == null ? "Unknown room" : room.getRoomNumber(),
                    allocation.getBedNumber(),
                    allocation.getAllocatedAt());
        }).toList();
    }

    /** Places the student in a bed, or moves the student to the new bed. */
    @Transactional
    public HostelAllocation allocate(AllocationRequest request) {
        if (request == null || request.studentId() == null || request.roomId() == null) {
            throw new BadRequestException("Choose a student and a room");
        }
        Student student = students.findById(request.studentId())
                .orElseThrow(() -> new NotFoundException("Student " + request.studentId() + " was not found"));
        HostelRoom room = getRoom(request.roomId());
        int capacity = orZero(room.getCapacity());
        int bed = request.bedNumber() == null ? 1 : request.bedNumber();
        if (bed < 1 || bed > capacity) {
            throw new BadRequestException("The bed number must be between 1 and the room capacity (" + capacity + ")");
        }

        allocations.findByRoomIdAndBedNumber(room.getId(), bed).ifPresent(existing -> {
            if (!Objects.equals(existing.getStudentId(), student.getId())) {
                throw new ConflictException("That bed is already taken by another student");
            }
        });

        HostelAllocation allocation = allocations.findByStudentId(student.getId()).orElseGet(HostelAllocation::new);
        if (allocation.getId() == null) {
            allocation.setStudentId(student.getId());
            allocation.setAllocatedAt(LocalDateTime.now());
        }
        allocation.setRoomId(room.getId());
        allocation.setBedNumber(bed);
        return allocations.save(allocation);
    }

    @Transactional
    public void release(Long id) {
        HostelAllocation allocation = allocations.findById(id)
                .orElseThrow(() -> new NotFoundException("Allocation " + id + " was not found"));
        allocations.delete(allocation);
    }

    /** The hostel room of the signed-in student. */
    @Transactional(readOnly = true)
    public MyHostelView myHostel(User user) {
        Student student = students.findByUserId(user.getId())
                .orElseThrow(() -> new NotFoundException("No student record is linked to this account"));
        return allocations.findByStudentId(student.getId())
                .map(allocation -> {
                    HostelRoom room = rooms.findById(allocation.getRoomId()).orElse(null);
                    Hostel hostel = room == null ? null : hostels.findById(room.getHostelId()).orElse(null);
                    return new MyHostelView(true,
                            hostel == null ? "Not set" : hostel.getName(),
                            hostel == null ? null : hostel.getType(),
                            room == null ? "Not set" : room.getRoomNumber(),
                            room == null ? null : room.getFloor(),
                            allocation.getBedNumber(),
                            hostel == null ? null : hostel.getWardenName(),
                            hostel == null ? null : hostel.getWardenPhone());
                })
                .orElseGet(() -> new MyHostelView(false, null, null, null, null, null, null, null));
    }

    private static boolean isBlank(String value) {
        return value == null || value.isBlank();
    }

    private static int orZero(Integer value) {
        return value == null ? 0 : value;
    }

    // -------------------------------------------------------------------- views

    public record HostelView(Long id, String name, String type, String wardenName, String wardenPhone,
                             int roomCount, int capacity, int occupied) {
    }

    public record RoomView(Long id, Long hostelId, String hostelName, String roomNumber, Integer floor,
                           int capacity, int occupied) {
    }

    public record AllocationView(Long id, Long studentId, String studentName, String rollNo,
                                 Long roomId, Long hostelId, String hostelName, String roomNumber,
                                 Integer bedNumber, LocalDateTime allocatedAt) {
    }

    public record MyHostelView(boolean allocated, String hostelName, String type, String roomNumber,
                               Integer floor, Integer bedNumber, String wardenName, String wardenPhone) {
    }

    public record HostelRequest(String name, String type, String wardenName, String wardenPhone) {
    }

    public record RoomRequest(Long hostelId, String roomNumber, Integer floor, Integer capacity) {
    }

    public record AllocationRequest(Long studentId, Long roomId, Integer bedNumber) {
    }
}
