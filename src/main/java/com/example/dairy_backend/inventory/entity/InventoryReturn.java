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
@Table(name = "inventory_returns")
@Getter
@Setter
public class InventoryReturn {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "order_item_id", nullable = false, unique = true)
    private Long orderItemId;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "branch_id", nullable = false)
    private Branch branch;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "variant_id", nullable = false)
    private ProductVariant variant;

    @Column(name = "returned_qty", nullable = false, precision = 12, scale = 3)
    private BigDecimal returnedQty;

    @Column(name = "sellable_qty", nullable = false, precision = 12, scale = 3)
    private BigDecimal sellableQty;

    @Column(name = "damaged_qty", nullable = false, precision = 12, scale = 3)
    private BigDecimal damagedQty;

    @Column(name = "expiry_date")
    private LocalDate expiryDate;

    @Column(nullable = false, columnDefinition = "text")
    private String reason;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt = Instant.now();

    @Column(name = "created_by", updatable = false)
    private Long createdBy;
}
