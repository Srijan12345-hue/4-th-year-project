package com.example.demo.hostel;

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
@RequestMapping("/api/hostels")
public class HostelController {

    private final HostelService hostelService;
    private final CurrentUser currentUser;

    public HostelController(HostelService hostelService, CurrentUser currentUser) {
        this.hostelService = hostelService;
        this.currentUser = currentUser;
    }

    @GetMapping
    public List<HostelService.HostelView> list() {
        return hostelService.listHostels();
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Hostel> create(@RequestBody HostelService.HostelRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(hostelService.createHostel(request));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public Hostel update(@PathVariable Long id, @RequestBody HostelService.HostelRequest request) {
        return hostelService.updateHostel(id, request);
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        hostelService.deleteHostel(id);
        return ResponseEntity.noContent().build();
    }

    // ------------------------------------------------------------------ rooms

    @GetMapping("/rooms")
    public List<HostelService.RoomView> rooms() {
        return hostelService.listRooms();
    }

    @PostMapping("/rooms")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<HostelRoom> createRoom(@RequestBody HostelService.RoomRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(hostelService.createRoom(request));
    }

    @DeleteMapping("/rooms/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> deleteRoom(@PathVariable Long id) {
        hostelService.deleteRoom(id);
        return ResponseEntity.noContent().build();
    }

    // ------------------------------------------------------------ allocations

    @GetMapping("/allocations")
    @PreAuthorize("hasAnyRole('ADMIN','FACULTY')")
    public List<HostelService.AllocationView> allocations() {
        return hostelService.listAllocations();
    }

    @PostMapping("/allocations")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<HostelAllocation> allocate(@RequestBody HostelService.AllocationRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(hostelService.allocate(request));
    }

    @DeleteMapping("/allocations/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> release(@PathVariable Long id) {
        hostelService.release(id);
        return ResponseEntity.noContent().build();
    }

    /** The hostel room of the signed-in student. */
    @GetMapping("/me")
    @PreAuthorize("hasRole('STUDENT')")
    public HostelService.MyHostelView mine() {
        return hostelService.myHostel(currentUser.require());
    }
}
