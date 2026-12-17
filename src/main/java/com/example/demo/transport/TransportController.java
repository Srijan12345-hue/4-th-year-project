package com.example.demo.transport;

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
@RequestMapping("/api/transport")
public class TransportController {

    private final TransportService transportService;
    private final CurrentUser currentUser;

    public TransportController(TransportService transportService, CurrentUser currentUser) {
        this.transportService = transportService;
        this.currentUser = currentUser;
    }

    // ----------------------------------------------------------------- vehicles

    @GetMapping("/vehicles")
    public List<TransportService.VehicleView> vehicles() {
        return transportService.listVehicles();
    }

    @PostMapping("/vehicles")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<TransportVehicle> createVehicle(@RequestBody TransportService.VehicleRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(transportService.createVehicle(request));
    }

    @PutMapping("/vehicles/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public TransportVehicle updateVehicle(@PathVariable Long id,
                                          @RequestBody TransportService.VehicleRequest request) {
        return transportService.updateVehicle(id, request);
    }

    @DeleteMapping("/vehicles/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> deleteVehicle(@PathVariable Long id) {
        transportService.deleteVehicle(id);
        return ResponseEntity.noContent().build();
    }

    // ------------------------------------------------------------------- routes

    /** The routes and their times are open to every signed-in account. */
    @GetMapping("/routes")
    public List<TransportService.RouteView> routes() {
        return transportService.listRoutes();
    }

    @PostMapping("/routes")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<TransportRoute> createRoute(@RequestBody TransportService.RouteRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(transportService.createRoute(request));
    }

    @PutMapping("/routes/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public TransportRoute updateRoute(@PathVariable Long id, @RequestBody TransportService.RouteRequest request) {
        return transportService.updateRoute(id, request);
    }

    @DeleteMapping("/routes/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> deleteRoute(@PathVariable Long id) {
        transportService.deleteRoute(id);
        return ResponseEntity.noContent().build();
    }

    // -------------------------------------------------------------- allocations

    @GetMapping("/allocations")
    @PreAuthorize("hasAnyRole('ADMIN','FACULTY')")
    public List<TransportService.AllocationView> allocations() {
        return transportService.listAllocations();
    }

    @PostMapping("/allocations")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<TransportAllocation> allocate(@RequestBody TransportService.AllocationRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(transportService.allocate(request));
    }

    @DeleteMapping("/allocations/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> release(@PathVariable Long id) {
        transportService.release(id);
        return ResponseEntity.noContent().build();
    }

    /** The bus seat of the signed-in student. */
    @GetMapping("/me")
    @PreAuthorize("hasRole('STUDENT')")
    public TransportService.MyTransportView mine() {
        return transportService.myTransport(currentUser.require());
    }
}
