package com.example.demo.classroom;

import com.example.demo.security.CurrentUser;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/classrooms")
public class ClassroomController {

    private final ClassroomService classroomService;
    private final CurrentUser currentUser;

    public ClassroomController(ClassroomService classroomService, CurrentUser currentUser) {
        this.classroomService = classroomService;
        this.currentUser = currentUser;
    }

    // -------------------------------------------------------------------- rooms

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN','FACULTY')")
    public List<ClassroomService.RoomView> rooms() {
        return classroomService.listRooms();
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Classroom> createRoom(@RequestBody ClassroomService.RoomRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(classroomService.createRoom(request));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public Classroom updateRoom(@PathVariable Long id, @RequestBody ClassroomService.RoomRequest request) {
        return classroomService.updateRoom(id, request);
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> deleteRoom(@PathVariable Long id) {
        classroomService.deleteRoom(id);
        return ResponseEntity.noContent().build();
    }

    // ----------------------------------------------------------------- sections

    /** Every section with its students, its classroom and its lab. */
    @GetMapping("/sections")
    @PreAuthorize("hasAnyRole('ADMIN','FACULTY')")
    public List<ClassroomService.SectionView> sections() {
        return classroomService.listSections();
    }

    /** Allots the classroom and the lab of one section. */
    @PutMapping("/sections")
    @PreAuthorize("hasRole('ADMIN')")
    public List<ClassroomService.SectionView> allotSection(@RequestBody ClassroomService.SectionRequest request) {
        return classroomService.allotSection(request);
    }

    /** The classroom and the lab of the signed-in student. */
    @GetMapping("/me")
    @PreAuthorize("hasRole('STUDENT')")
    public ClassroomService.MyClassView mine() {
        return classroomService.myClass(currentUser.require());
    }
}
