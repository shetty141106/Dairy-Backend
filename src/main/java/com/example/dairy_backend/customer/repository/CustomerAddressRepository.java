package com.example.dairy_backend.customer.repository;

import com.example.dairy_backend.branch.entity.ActiveStatus;
import com.example.dairy_backend.customer.entity.CustomerAddress;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface CustomerAddressRepository extends JpaRepository<CustomerAddress, Long> {
    List<CustomerAddress> findByCustomerUserIdAndStatus(Long customerId, ActiveStatus status);
    Optional<CustomerAddress> findByIdAndCustomerUserId(Long id, Long customerId);
}