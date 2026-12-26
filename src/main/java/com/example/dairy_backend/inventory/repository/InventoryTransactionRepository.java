package com.example.dairy_backend.inventory.repository;

import com.example.dairy_backend.inventory.entity.InventoryTransaction;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface InventoryTransactionRepository extends JpaRepository<InventoryTransaction, Long> {
    List<InventoryTransaction> findByBranchIdOrderByCreatedAtDesc(Long branchId);
    List<InventoryTransaction> findByBranchIdAndVariantIdOrderByCreatedAtDesc(Long branchId, Long variantId);
}