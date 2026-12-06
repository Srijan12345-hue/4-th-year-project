package com.example.demo.library;

import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;

public interface IssueRepository extends JpaRepository<Issue, Long> {

    List<Issue> findByBookIdAndReturnedOrderByIssueDateDesc(Long bookId, boolean returned);

    List<Issue> findByIssuedToIdAndIssuedToTypeOrderByIssueDateDesc(Long issuedToId, String issuedToType);

    List<Issue> findByReturnedFalseOrderByIssueDateDesc();

    long countByReturnedFalseAndDueDateBefore(LocalDate date);

    long countByBookIdAndReturned(Long bookId, boolean returned);
}