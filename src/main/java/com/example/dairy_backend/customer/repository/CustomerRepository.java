package com.example.dairy_backend.customer.repository;

import com.example.dairy_backend.customer.entity.Customer;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface CustomerRepository extends JpaRepository<Customer, Long> {
    List<Customer> findByBranchId(Long branchId);
    boolean existsByCustomerCode(String customerCode);
}