package com.example.dairy_backend.inventory.entity;

import com.example.dairy_backend.branch.entity.Branch;
import com.example.dairy_backend.common.entity.BaseEntity;
import com.example.dairy_backend.product.entity.ProductVariant;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import java.math.BigDecimal;

@Entity
@Table(name = "stock_balances")
@Getter
@Setter
public class StockBalance extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "branch_id", nullable = false)
    private Branch branch;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "variant_id", nullable = false)
    private ProductVariant variant;

    @Column(name = "available_qty", nullable = false, precision = 12, scale = 3)
    private BigDecimal availableQty = BigDecimal.ZERO;

    @Column(name = "reserved_qty", nullable = false, precision = 12, scale = 3)
    private BigDecimal reservedQty = BigDecimal.ZERO;

    @Column(name = "dispatched_qty", nullable = false, precision = 12, scale = 3)
    private BigDecimal dispatchedQty = BigDecimal.ZERO;

    @Version
    private Long version;
}