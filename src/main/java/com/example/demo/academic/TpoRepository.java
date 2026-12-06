package com.example.demo.academic;

import com.example.demo.user.UserRepository;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface TpoRepository extends JpaRepository<Tpo, Long> {

    Optional<Tpo> findByName(String name);

    Optional<Tpo> findByActiveTrue();

    List<Tpo> findAllByOrderByName();

    long countByActiveTrue();
}