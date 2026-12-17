package com.example.demo.transport;

import com.example.demo.academic.Student;
import com.example.demo.academic.StudentRepository;
import com.example.demo.common.BadRequestException;
import com.example.demo.common.ConflictException;
import com.example.demo.common.NotFoundException;
import com.example.demo.user.User;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;

/** College buses, their routes, and the seat of each student. */
@Service
public class TransportService {

    private final TransportVehicleRepository vehicles;
    private final TransportRouteRepository routes;
    private final TransportAllocationRepository allocations;
    private final StudentRepository students;

    public TransportService(TransportVehicleRepository vehicles, TransportRouteRepository routes,
                            TransportAllocationRepository allocations, StudentRepository students) {
        this.vehicles = vehicles;
        this.routes = routes;
        this.allocations = allocations;
        this.students = students;
    }

    // ----------------------------------------------------------------- vehicles

    @Transactional(readOnly = true)
    public List<VehicleView> listVehicles() {
        Map<Long, Long> routesByVehicle = routes.findAll().stream()
                .filter(route -> route.getVehicleId() != null)
                .collect(Collectors.groupingBy(TransportRoute::getVehicleId, Collectors.counting()));

        return vehicles.findAll().stream()
                .sorted((a, b) -> a.getName().compareToIgnoreCase(b.getName()))
                .map(vehicle -> new VehicleView(vehicle.getId(), vehicle.getName(), vehicle.getRegistrationNo(),
                        vehicle.getDriverName(), vehicle.getDriverPhone(), orZero(vehicle.getCapacity()),
                        vehicle.isActive(),
                        (int) (long) routesByVehicle.getOrDefault(vehicle.getId(), 0L)))
                .toList();
    }

    @Transactional
    public TransportVehicle createVehicle(VehicleRequest request) {
        validateVehicle(request, null);
        TransportVehicle vehicle = new TransportVehicle();
        apply(vehicle, request);
        return vehicles.save(vehicle);
    }

    @Transactional
    public TransportVehicle updateVehicle(Long id, VehicleRequest request) {
        TransportVehicle vehicle = getVehicle(id);
        validateVehicle(request, id);
        apply(vehicle, request);
        return vehicles.save(vehicle);
    }

    @Transactional
    public void deleteVehicle(Long id) {
        TransportVehicle vehicle = getVehicle(id);
        if (routes.countByVehicleId(id) > 0) {
            throw new ConflictException("A route still uses this bus; change the route first");
        }
        vehicles.delete(vehicle);
    }

    private TransportVehicle getVehicle(Long id) {
        return vehicles.findById(id).orElseThrow(() -> new NotFoundException("Bus " + id + " was not found"));
    }

    private void validateVehicle(VehicleRequest request, Long existingId) {
        if (request == null || isBlank(request.name())) {
            throw new BadRequestException("A bus name is required");
        }
        vehicles.findByNameIgnoreCase(request.name().trim()).ifPresent(existing -> {
            if (!Objects.equals(existing.getId(), existingId)) {
                throw new ConflictException("A bus named " + request.name() + " already exists");
            }
        });
        if (request.capacity() != null && (request.capacity() < 1 || request.capacity() > 100)) {
            throw new BadRequestException("The bus capacity must be between 1 and 100");
        }
    }

    private void apply(TransportVehicle vehicle, VehicleRequest request) {
        vehicle.setName(request.name().trim());
        vehicle.setRegistrationNo(trimToNull(request.registrationNo()));
        vehicle.setDriverName(trimToNull(request.driverName()));
        vehicle.setDriverPhone(trimToNull(request.driverPhone()));
        vehicle.setCapacity(request.capacity() == null ? 40 : request.capacity());
        vehicle.setActive(request.active() == null || request.active());
    }

    // ------------------------------------------------------------------- routes

    @Transactional(readOnly = true)
    public List<RouteView> listRoutes() {
        Map<Long, Long> takenByRoute = allocations.findAll().stream()
                .collect(Collectors.groupingBy(TransportAllocation::getRouteId, Collectors.counting()));
        Map<Long, TransportVehicle> vehicleById = vehicles.findAll().stream()
                .collect(Collectors.toMap(TransportVehicle::getId, Function.identity()));

        return routes.findAllByOrderByNameAsc().stream().map(route -> {
            TransportVehicle vehicle = route.getVehicleId() == null ? null : vehicleById.get(route.getVehicleId());
            return new RouteView(route.getId(), route.getName(), route.getVehicleId(),
                    vehicle == null ? null : vehicle.getName(),
                    vehicle == null ? null : vehicle.getRegistrationNo(),
                    vehicle == null ? null : vehicle.getDriverName(),
                    vehicle == null ? null : vehicle.getDriverPhone(),
                    route.getStartPoint(), route.getEndPoint(), route.getStops(),
                    route.getDepartureTime(), route.getReturnTime(), route.getFee(),
                    (int) (long) takenByRoute.getOrDefault(route.getId(), 0L));
        }).toList();
    }

    @Transactional
    public TransportRoute createRoute(RouteRequest request) {
        validateRoute(request, null);
        TransportRoute route = new TransportRoute();
        apply(route, request);
        return routes.save(route);
    }

    @Transactional
    public TransportRoute updateRoute(Long id, RouteRequest request) {
        TransportRoute route = getRoute(id);
        validateRoute(request, id);
        apply(route, request);
        return routes.save(route);
    }

    @Transactional
    public void deleteRoute(Long id) {
        TransportRoute route = getRoute(id);
        if (allocations.countByRouteId(id) > 0) {
            throw new ConflictException("Students are still on this route; remove them first");
        }
        routes.delete(route);
    }

    private TransportRoute getRoute(Long id) {
        return routes.findById(id).orElseThrow(() -> new NotFoundException("Route " + id + " was not found"));
    }

    private void validateRoute(RouteRequest request, Long existingId) {
        if (request == null || isBlank(request.name())) {
            throw new BadRequestException("A route name is required");
        }
        routes.findByNameIgnoreCase(request.name().trim()).ifPresent(existing -> {
            if (!Objects.equals(existing.getId(), existingId)) {
                throw new ConflictException("A route named " + request.name() + " already exists");
            }
        });
        if (request.vehicleId() != null) {
            getVehicle(request.vehicleId());
        }
        if (request.fee() != null && request.fee().compareTo(BigDecimal.ZERO) < 0) {
            throw new BadRequestException("The fee must be zero or more");
        }
    }

    private void apply(TransportRoute route, RouteRequest request) {
        route.setName(request.name().trim());
        route.setVehicleId(request.vehicleId());
        route.setStartPoint(trimToNull(request.startPoint()));
        route.setEndPoint(trimToNull(request.endPoint()));
        route.setStops(trimToNull(request.stops()));
        route.setDepartureTime(time(request.departureTime()));
        route.setReturnTime(time(request.returnTime()));
        route.setFee(request.fee() == null ? BigDecimal.ZERO : request.fee().setScale(2, RoundingMode.HALF_UP));
    }

    /** The time must look like 07:30, or it is left empty. */
    private String time(String value) {
        if (isBlank(value)) {
            return null;
        }
        String time = value.trim();
        if (!time.matches("([01]\\d|2[0-3]):[0-5]\\d")) {
            throw new BadRequestException("Write the time as HH:mm, for example 07:30");
        }
        return time;
    }

    // -------------------------------------------------------------- allocations

    @Transactional(readOnly = true)
    public List<AllocationView> listAllocations() {
        Map<Long, Student> studentById = students.findAll().stream()
                .collect(Collectors.toMap(Student::getId, Function.identity()));
        Map<Long, TransportRoute> routeById = routes.findAll().stream()
                .collect(Collectors.toMap(TransportRoute::getId, Function.identity()));
        Map<Long, TransportVehicle> vehicleById = vehicles.findAll().stream()
                .collect(Collectors.toMap(TransportVehicle::getId, Function.identity()));

        return allocations.findAll().stream().map(allocation -> {
            Student student = studentById.get(allocation.getStudentId());
            TransportRoute route = routeById.get(allocation.getRouteId());
            TransportVehicle vehicle = route == null || route.getVehicleId() == null
                    ? null : vehicleById.get(route.getVehicleId());
            return new AllocationView(
                    allocation.getId(),
                    allocation.getStudentId(),
                    student == null ? "Unknown student" : student.getFullName(),
                    student == null ? null : student.getRollNo(),
                    allocation.getRouteId(),
                    route == null ? "Unknown route" : route.getName(),
                    allocation.getStopName(),
                    vehicle == null ? null : vehicle.getName(),
                    route == null ? null : route.getDepartureTime(),
                    allocation.getAllocatedAt());
        }).toList();
    }

    /** Gives the student a seat on a route, or moves the student to the new route. */
    @Transactional
    public TransportAllocation allocate(AllocationRequest request) {
        if (request == null || request.studentId() == null || request.routeId() == null) {
            throw new BadRequestException("Choose a student and a route");
        }
        Student student = students.findById(request.studentId())
                .orElseThrow(() -> new NotFoundException("Student " + request.studentId() + " was not found"));
        TransportRoute route = getRoute(request.routeId());

        TransportAllocation allocation = allocations.findByStudentId(student.getId())
                .orElseGet(TransportAllocation::new);
        if (allocation.getId() == null) {
            allocation.setStudentId(student.getId());
            allocation.setAllocatedAt(LocalDateTime.now());
        }
        allocation.setRouteId(route.getId());
        allocation.setStopName(trimToNull(request.stopName()));
        return allocations.save(allocation);
    }

    @Transactional
    public void release(Long id) {
        TransportAllocation allocation = allocations.findById(id)
                .orElseThrow(() -> new NotFoundException("Seat " + id + " was not found"));
        allocations.delete(allocation);
    }

    /** The bus seat of the signed-in student. */
    @Transactional(readOnly = true)
    public MyTransportView myTransport(User user) {
        Student student = students.findByUserId(user.getId())
                .orElseThrow(() -> new NotFoundException("No student record is linked to this account"));
        return allocations.findByStudentId(student.getId())
                .map(allocation -> {
                    TransportRoute route = routes.findById(allocation.getRouteId()).orElse(null);
                    TransportVehicle vehicle = route == null || route.getVehicleId() == null
                            ? null : vehicles.findById(route.getVehicleId()).orElse(null);
                    return new MyTransportView(true,
                            route == null ? "Not set" : route.getName(),
                            allocation.getStopName(),
                            route == null ? null : route.getStartPoint(),
                            route == null ? null : route.getEndPoint(),
                            route == null ? null : route.getDepartureTime(),
                            route == null ? null : route.getReturnTime(),
                            route == null ? null : route.getFee(),
                            route == null ? null : route.getStops(),
                            vehicle == null ? null : vehicle.getName(),
                            vehicle == null ? null : vehicle.getRegistrationNo(),
                            vehicle == null ? null : vehicle.getDriverName(),
                            vehicle == null ? null : vehicle.getDriverPhone());
                })
                .orElseGet(() -> new MyTransportView(false, null, null, null, null, null, null, null, null,
                        null, null, null, null));
    }

    private static String trimToNull(String value) {
        return isBlank(value) ? null : value.trim();
    }

    private static boolean isBlank(String value) {
        return value == null || value.isBlank();
    }

    private static int orZero(Integer value) {
        return value == null ? 0 : value;
    }

    // -------------------------------------------------------------------- views

    public record VehicleView(Long id, String name, String registrationNo, String driverName, String driverPhone,
                              int capacity, boolean active, int routeCount) {
    }

    public record RouteView(Long id, String name, Long vehicleId, String vehicleName, String registrationNo,
                            String driverName, String driverPhone, String startPoint, String endPoint,
                            String stops, String departureTime, String returnTime, BigDecimal fee, int riders) {
    }

    public record AllocationView(Long id, Long studentId, String studentName, String rollNo, Long routeId,
                                 String routeName, String stopName, String vehicleName, String departureTime,
                                 LocalDateTime allocatedAt) {
    }

    public record MyTransportView(boolean allotted, String routeName, String stopName, String startPoint,
                                  String endPoint, String departureTime, String returnTime, BigDecimal fee,
                                  String stops, String vehicleName, String registrationNo, String driverName,
                                  String driverPhone) {
    }

    public record VehicleRequest(String name, String registrationNo, String driverName, String driverPhone,
                                 Integer capacity, Boolean active) {
    }

    public record RouteRequest(String name, Long vehicleId, String startPoint, String endPoint, String stops,
                               String departureTime, String returnTime, BigDecimal fee) {
    }

    public record AllocationRequest(Long studentId, Long routeId, String stopName) {
    }
}
