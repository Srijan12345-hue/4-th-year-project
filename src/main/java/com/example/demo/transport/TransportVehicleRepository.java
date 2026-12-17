package com.example.demo.transport;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface TransportVehicleRepository extends JpaRepository<TransportVehicle, Long> {

    Optional<TransportVehicle> findByNameIgnoreCase(String name);
}
