package com.example.dairy_backend.purchase.repository;
import com.example.dairy_backend.purchase.entity.SupplierPayment;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
public interface SupplierPaymentRepository extends JpaRepository<SupplierPayment,Long> {
    List<SupplierPayment> findBySupplierIdOrderByPaidOnDesc(Long supplierId);
}