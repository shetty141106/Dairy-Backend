package com.example.dairy_backend.inventory.entity;

import com.example.dairy_backend.branch.entity.Branch;
import com.example.dairy_backend.product.entity.ProductVariant;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

@Entity
@Table(name = "stock_batches")
@Getter
@Setter
public class StockBatch {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "branch_id", nullable = false)
    private Branch branch;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "variant_id", nullable = false)
    private ProductVariant variant;

    @Column(name = "batch_no", nullable = false, length = 60)
    private String batchNo;

    @Column(name = "received_on", nullable = false)
    private LocalDate receivedOn = LocalDate.now();

    @Column(name = "expiry_date")
    private LocalDate expiryDate;

    @Column(name = "qty_received", nullable = false, precision = 12, scale = 3)
    private BigDecimal qtyReceived;

    @Column(name = "qty_remaining", nullable = false, precision = 12, scale = 3)
    private BigDecimal qtyRemaining;

    @Column(name = "purchase_item_id")
    private Long purchaseItemId;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt = Instant.now();

    @Column(name = "created_by", updatable = false)
    private Long createdBy;
}