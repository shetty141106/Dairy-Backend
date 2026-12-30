package com.example.dairy_backend.billing.repository;

import com.example.dairy_backend.billing.entity.Invoice;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface InvoiceRepository extends JpaRepository<Invoice, Long> {
    List<Invoice> findByCustomerUserIdOrderByPeriodFromDesc(Long customerId);
}