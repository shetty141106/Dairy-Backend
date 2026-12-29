package com.example.dairy_backend.delivery.repository;

import com.example.dairy_backend.delivery.entity.DeliveryStop;
import com.example.dairy_backend.delivery.entity.DeliveryStopStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface DeliveryStopRepository extends JpaRepository<DeliveryStop, Long> {
    boolean existsByOrderId(Long orderId);
    List<DeliveryStop> findByStatus(DeliveryStopStatus status);
}