package com.example.dairy_backend.billing.repository;

import com.example.dairy_backend.billing.entity.CustomerLedgerEntry;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import java.math.BigDecimal;
import java.util.List;

public interface CustomerLedgerEntryRepository extends JpaRepository<CustomerLedgerEntry, Long> {
    List<CustomerLedgerEntry> findByCustomerUserIdOrderByCreatedAtDesc(Long customerId);

    @Query("SELECT COALESCE(SUM(e.amount), 0) FROM CustomerLedgerEntry e WHERE e.customer.userId = :customerId")
    BigDecimal getBalance(Long customerId);
}