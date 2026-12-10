package com.example.demo.library;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface IssueRepository extends JpaRepository<Issue, Long> {

    List<Issue> findByBookIdAndReturnedOrderByIssueDateDesc(Long bookId, boolean returned);

    List<Issue> findByIssuedToIdAndIssuedToTypeOrderByIssueDateDesc(Long issuedToId, String issuedToType);

    List<Issue> findByReturnedFalseOrderByIssueDateDesc();

    List<Issue> findByStatusOrderByIssueDateDesc(String status);
}