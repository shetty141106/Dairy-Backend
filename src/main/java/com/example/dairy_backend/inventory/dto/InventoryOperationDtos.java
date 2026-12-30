package com.example.dairy_backend.inventory.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public final class InventoryOperationDtos {
    private InventoryOperationDtos() {}

    public record TransferLineRequest(
            @NotNull Long variantId,
            @NotNull @DecimalMin("0.001") BigDecimal quantity
    ) {}

    public record CreateTransferRequest(
            @NotNull Long sourceBranchId,
            @NotNull Long destinationBranchId,
            @NotEmpty List<@Valid TransferLineRequest> items,
            String notes
    ) {}

    public record TransferResponse(
            Long id, String transferNo, Long sourceBranchId, Long destinationBranchId,
            String status, String notes
    ) {}

    public record DeliveryCompletionRequest(
            @NotNull Long branchId,
            @NotNull Long orderItemId
    ) {}

    public record ReturnRequest(
            @NotNull Long branchId,
            @NotNull Long variantId,
            @NotNull Long orderItemId,
            @NotNull @DecimalMin("0.001") BigDecimal returnedQuantity,
            @NotNull @DecimalMin("0.000") BigDecimal sellableQuantity,
            @NotNull @DecimalMin("0.000") BigDecimal damagedQuantity,
            LocalDate expiryDate,
            @NotBlank String reason
    ) {}

    public record ReturnResponse(
            Long id, Long orderItemId, BigDecimal returnedQuantity,
            BigDecimal sellableQuantity, BigDecimal damagedQuantity
    ) {}
}