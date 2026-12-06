package com.example.demo.booking;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface CampusResourceRepository extends JpaRepository<CampusResource, Long> {

    List<CampusResource> findByActiveTrue();

    List<CampusResource> findByType(ResourceType type);
}
