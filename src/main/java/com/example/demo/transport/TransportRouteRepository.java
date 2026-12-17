package com.example.demo.transport;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface TransportRouteRepository extends JpaRepository<TransportRoute, Long> {

    Optional<TransportRoute> findByNameIgnoreCase(String name);

    List<TransportRoute> findAllByOrderByNameAsc();

    long countByVehicleId(Long vehicleId);
}
