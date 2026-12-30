package com.example.dairy_backend.supplier.repository;
import com.example.dairy_backend.supplier.entity.Supplier;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
public interface SupplierRepository extends JpaRepository<Supplier,Long> {
    boolean existsByPhone(String phone);
    List<Supplier> findByNameContainingIgnoreCaseOrPhoneContaining(String name,String phone);
}