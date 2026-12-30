package com.example.dairy_backend.purchase.entity;

import com.example.dairy_backend.branch.entity.Branch;
import com.example.dairy_backend.common.entity.BaseEntity;
import com.example.dairy_backend.supplier.entity.Supplier;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name="purchases")
@Getter @Setter
public class Purchase extends BaseEntity {
    @Column(name="purchase_no", nullable=false, unique=true, length=40) private String purchaseNo;
    @ManyToOne(fetch=FetchType.LAZY, optional=false) @JoinColumn(name="branch_id") private Branch branch;
    @ManyToOne(fetch=FetchType.LAZY, optional=false) @JoinColumn(name="supplier_id") private Supplier supplier;
    @Column(name="invoice_no", length=60) private String invoiceNo;
    @Column(name="purchase_date", nullable=false) private LocalDate purchaseDate;
    @Enumerated(EnumType.STRING) @Column(nullable=false, length=30) private PurchaseStatus status = PurchaseStatus.DRAFT;
    @Column(nullable=false, precision=12, scale=2) private BigDecimal subtotal = BigDecimal.ZERO;
    @Column(name="tax_amount", nullable=false, precision=12, scale=2) private BigDecimal taxAmount = BigDecimal.ZERO;
    @Column(name="total_amount", nullable=false, precision=12, scale=2) private BigDecimal totalAmount = BigDecimal.ZERO;
    @Column(name="paid_amount", nullable=false, precision=12, scale=2) private BigDecimal paidAmount = BigDecimal.ZERO;
    @Column(columnDefinition="text") private String notes;
    @OneToMany(mappedBy="purchase", cascade=CascadeType.ALL, orphanRemoval=true)
    private List<PurchaseItem> items = new ArrayList<>();
}