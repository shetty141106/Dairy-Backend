package com.example.dairy_backend.branch.repository;

import com.example.dairy_backend.branch.entity.Branch;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface BranchRepository extends JpaRepository<Branch, Long> {
    boolean existsByCode(String code);
    Optional<Branch> findByIsDefaultTrue();
}