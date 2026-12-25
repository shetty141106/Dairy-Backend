package com.example.dairy_backend.branch.repository;

import com.example.dairy_backend.branch.entity.DeliveryArea;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface DeliveryAreaRepository extends JpaRepository<DeliveryArea, Long> {
    List<DeliveryArea> findByBranchId(Long branchId);
}