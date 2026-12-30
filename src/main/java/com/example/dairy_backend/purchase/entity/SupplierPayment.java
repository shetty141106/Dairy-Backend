package com.example.dairy_backend.purchase.entity;

import com.example.dairy_backend.billing.entity.PaymentMethod;
import com.example.dairy_backend.supplier.entity.Supplier;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

@Entity
@Table(name="supplier_payments")
@Getter @Setter
public class SupplierPayment {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
    @ManyToOne(fetch=FetchType.LAZY, optional=false) @JoinColumn(name="supplier_id") private Supplier supplier;
    @ManyToOne(fetch=FetchType.LAZY) @JoinColumn(name="purchase_id") private Purchase purchase;
    @Column(nullable=false, precision=12, scale=2) private BigDecimal amount;
    @Enumerated(EnumType.STRING) @Column(nullable=false, length=30) private PaymentMethod method;
    @Column(name="paid_on", nullable=false) private LocalDate paidOn;
    @Column(length=100) private String reference;
    @Column(name="created_at", nullable=false, updatable=false) private Instant createdAt;
    @Column(name="created_by") private Long createdBy;
    @PrePersist protected void onCreate() { if(createdAt==null) createdAt=Instant.now(); }
}