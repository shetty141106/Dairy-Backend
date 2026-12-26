package com.example.dairy_backend.inventory.repository;

import com.example.dairy_backend.inventory.entity.StockBalance;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import java.util.List;
import java.util.Optional;

public interface StockBalanceRepository extends JpaRepository<StockBalance, Long> {
    Optional<StockBalance> findByBranchIdAndVariantId(Long branchId, Long variantId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT s FROM StockBalance s WHERE s.branch.id = :branchId AND s.variant.id = :variantId")
    Optional<StockBalance> findForUpdate(Long branchId, Long variantId);

    List<StockBalance> findByBranchId(Long branchId);
}