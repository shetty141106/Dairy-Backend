package com.example.dairy_backend.purchase.entity;

import com.example.dairy_backend.product.entity.ProductVariant;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import java.math.BigDecimal;
import java.time.LocalDate;

@Entity
@Table(name="purchase_items")
@Getter @Setter
public class PurchaseItem {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
    @ManyToOne(fetch=FetchType.LAZY, optional=false) @JoinColumn(name="purchase_id") private Purchase purchase;
    @ManyToOne(fetch=FetchType.LAZY, optional=false) @JoinColumn(name="variant_id") private ProductVariant variant;
    @Column(nullable=false, precision=12, scale=3) private BigDecimal quantity;
    @Column(name="purchase_rate", nullable=false, precision=12, scale=2) private BigDecimal purchaseRate;
    @Column(name="tax_percent", nullable=false, precision=5, scale=2) private BigDecimal taxPercent = BigDecimal.ZERO;
    @Column(name="line_total", nullable=false, precision=12, scale=2) private BigDecimal lineTotal;
    @Column(name="batch_no", length=60) private String batchNo;
    @Column(name="expiry_date") private LocalDate expiryDate;
}