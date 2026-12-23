package com.example.dairy_backend.auth.repository;

import com.example.dairy_backend.auth.entity.OtpPurpose;
import com.example.dairy_backend.auth.entity.OtpRequest;
import org.springframework.data.jpa.repository.JpaRepository;
import java.time.Instant;
import java.util.Optional;

public interface OtpRequestRepository extends JpaRepository<OtpRequest, Long> {
    Optional<OtpRequest> findTopByPhoneAndPurposeAndVerifiedAtIsNullOrderByCreatedAtDesc(
            String phone, OtpPurpose purpose);

    long countByPhoneAndPurposeAndCreatedAtAfter(String phone, OtpPurpose purpose, Instant since);
}