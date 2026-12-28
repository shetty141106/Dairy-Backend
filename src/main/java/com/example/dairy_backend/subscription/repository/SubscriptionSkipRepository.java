package com.example.dairy_backend.subscription.repository;

import com.example.dairy_backend.subscription.entity.SubscriptionSkip;
import org.springframework.data.jpa.repository.JpaRepository;
import java.time.LocalDate;
import java.util.Optional;

public interface SubscriptionSkipRepository extends JpaRepository<SubscriptionSkip, Long> {
    boolean existsBySubscriptionIdAndSkipDate(Long subscriptionId, LocalDate skipDate);
    Optional<SubscriptionSkip> findBySubscriptionIdAndSkipDate(Long subscriptionId, LocalDate skipDate);
}