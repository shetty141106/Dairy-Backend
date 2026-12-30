package com.example.dairy_backend.billing.repository;

import com.example.dairy_backend.billing.entity.Payment;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface PaymentRepository extends JpaRepository<Payment, Long> {
    List<Payment> findByCustomerUserIdOrderByCreatedAtDesc(Long customerId);
    Optional<Payment> findByIdempotencyKey(String idempotencyKey);
    Optional<Payment> findByGatewayPaymentId(String gatewayPaymentId);
}