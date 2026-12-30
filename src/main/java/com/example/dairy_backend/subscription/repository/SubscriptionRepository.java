package com.example.dairy_backend.subscription.repository;

import com.example.dairy_backend.subscription.entity.Subscription;
import com.example.dairy_backend.subscription.entity.SubscriptionStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface SubscriptionRepository extends JpaRepository<Subscription, Long> {
    List<Subscription> findByCustomerUserId(Long customerId);
    Optional<Subscription> findByIdAndCustomerUserId(Long id, Long customerId);
    List<Subscription> findByStatus(SubscriptionStatus status);
    long countByStatus(SubscriptionStatus status);
    long countByStatusAndCustomerBranchId(SubscriptionStatus status, Long branchId);
}