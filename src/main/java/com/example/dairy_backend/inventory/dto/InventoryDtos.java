package com.example.dairy_backend.inventory.dto;

import com.example.dairy_backend.inventory.entity.InventoryTxnType;
import com.example.dairy_backend.inventory.entity.ReservationStatus;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

public final class InventoryDtos {
    private InventoryDtos() {}

    public record OpeningStockRequest(
            @NotNull Long branchId,
            @NotNull Long variantId,
            @NotNull @DecimalMin("0.001") BigDecimal quantity,
            String batchNo,
            LocalDate expiryDate
    ) {}

    public record AdjustmentRequest(
            @NotNull Long branchId,
            @NotNull Long variantId,
            @NotNull InventoryTxnType type,   // ADJUSTMENT_IN or ADJUSTMENT_OUT
            @NotNull @DecimalMin("0.001") BigDecimal quantity,
            @NotBlank String reason
    ) {}

    public record WastageRequest(
            @NotNull Long branchId,
            @NotNull Long variantId,
            Long batchId,
            @NotNull @DecimalMin("0.001") BigDecimal quantity,
            @NotBlank String reason
    ) {}

    public record StockBalanceResponse(
            Long id,
            Long branchId,
            Long variantId,
            String sku,
            String productName,
            BigDecimal availableQty,
            BigDecimal reservedQty,
            BigDecimal dispatchedQty,
            BigDecimal lowStockThreshold,
            boolean lowStock
    ) {}

    public record StockBatchResponse(
            Long id,
            Long branchId,
            Long variantId,
            String batchNo,
            LocalDate receivedOn,
            LocalDate expiryDate,
            BigDecimal qtyReceived,
            BigDecimal qtyRemaining
    ) {}

    public record InventoryTxnResponse(
            Long id,
            Long branchId,
            Long variantId,
            Long batchId,
            InventoryTxnType txnType,
            BigDecimal quantity,
            String referenceType,
            Long referenceId,
            String reason,
            Long createdBy,
            Instant createdAt
    ) {}

    public record ReservationResponse(
            Long id,
            Long orderItemId,
            Long branchId,
            Long variantId,
            Long batchId,
            BigDecimal quantity,
            ReservationStatus status,
            Instant createdAt
    ) {}
}