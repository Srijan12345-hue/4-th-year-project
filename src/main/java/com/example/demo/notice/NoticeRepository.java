package com.example.demo.notice;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface NoticeRepository extends JpaRepository<Notice, Long> {

    List<Notice> findByOrderByCreatedAtDesc();

    List<Notice> findByCreatedByIdOrderByCreatedAtDesc(Long createdById);
}
