package com.example.dairy_backend.delivery.repository;

import com.example.dairy_backend.delivery.entity.DeliveryRun;
import org.springframework.data.jpa.repository.JpaRepository;
import java.time.LocalDate;
import java.util.List;

public interface DeliveryRunRepository extends JpaRepository<DeliveryRun, Long> {
    List<DeliveryRun> findByBranchIdAndDeliveryDate(Long branchId, LocalDate deliveryDate);
    List<DeliveryRun> findByDeliveryPartnerIdAndDeliveryDate(Long partnerId, LocalDate deliveryDate);
}