package com.example.dairy_backend.inventory.repository;

import com.example.dairy_backend.inventory.entity.StockBatch;
import org.springframework.data.jpa.repository.JpaRepository;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public interface StockBatchRepository extends JpaRepository<StockBatch, Long> {
    // FEFO order: earliest expiring batch first
    List<StockBatch> findByBranchIdAndVariantIdAndQtyRemainingGreaterThanOrderByExpiryDateAscIdAsc(
            Long branchId, Long variantId, BigDecimal zero);

    List<StockBatch> findByBranchIdAndExpiryDateLessThanEqualAndQtyRemainingGreaterThanOrderByExpiryDateAsc(
            Long branchId, LocalDate expiryLimit, BigDecimal zero);
}