package com.example.dairy_backend.branch.repository;

import com.example.dairy_backend.branch.entity.DeliverySlot;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface DeliverySlotRepository extends JpaRepository<DeliverySlot, Long> {
    List<DeliverySlot> findByBranchId(Long branchId);
}