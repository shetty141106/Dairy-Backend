package com.example.dairy_backend.branch.repository;

import com.example.dairy_backend.branch.entity.FailureReason;
import org.springframework.data.jpa.repository.JpaRepository;

public interface FailureReasonRepository extends JpaRepository<FailureReason, Long> {
    boolean existsByCode(String code);
    java.util.List<FailureReason> findByStatusOrderByLabelAsc(com.example.dairy_backend.branch.entity.ActiveStatus status);
}