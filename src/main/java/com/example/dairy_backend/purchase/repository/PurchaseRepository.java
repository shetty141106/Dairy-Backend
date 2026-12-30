package com.example.dairy_backend.purchase.repository;
import com.example.dairy_backend.purchase.entity.Purchase;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;
public interface PurchaseRepository extends JpaRepository<Purchase,Long> {
    List<Purchase> findByBranchIdOrderByPurchaseDateDesc(Long branchId);
    Optional<Purchase> findByIdAndBranchId(Long id,Long branchId);
}