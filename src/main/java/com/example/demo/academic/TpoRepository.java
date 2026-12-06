package com.example.demo.academic;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface TpoRepository extends JpaRepository<Tpo, Long> {

    List<Tpo> findAllByOrderByName();
}