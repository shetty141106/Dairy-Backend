package com.example.dairy_backend.purchase.dto;

import com.example.dairy_backend.billing.entity.PaymentMethod;
import com.example.dairy_backend.purchase.entity.PurchaseStatus;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public final class PurchaseDtos {
    private PurchaseDtos() {}
    public record PurchaseItemRequest(@NotNull Long variantId,
        @NotNull @DecimalMin(value="0.001") BigDecimal quantity,
        @NotNull @DecimalMin(value="0.01") BigDecimal purchaseRate,
        @NotNull @DecimalMin("0.00") @DecimalMax("100.00") BigDecimal taxPercent,
        @Size(max=60) String batchNo, LocalDate expiryDate) {}
    public record PurchaseRequest(@NotNull Long branchId,@NotNull Long supplierId,
        @Size(max=60) String invoiceNo,@NotNull LocalDate purchaseDate,String notes,
        @NotEmpty List<@Valid PurchaseItemRequest> items) {}
    public record PurchaseItemResponse(Long id,Long variantId,String sku,BigDecimal quantity,
        BigDecimal purchaseRate,BigDecimal taxPercent,BigDecimal lineTotal,String batchNo,LocalDate expiryDate) {}
    public record PurchaseResponse(Long id,String purchaseNo,Long branchId,Long supplierId,
        String supplierName,String invoiceNo,LocalDate purchaseDate,PurchaseStatus status,
        BigDecimal subtotal,BigDecimal taxAmount,BigDecimal totalAmount,BigDecimal paidAmount,
        BigDecimal outstanding,String notes,List<PurchaseItemResponse> items) {}
    public record SupplierPaymentRequest(@NotNull Long supplierId,Long purchaseId,
        @NotNull @DecimalMin("0.01") BigDecimal amount,@NotNull PaymentMethod method,
        @NotNull LocalDate paidOn,@Size(max=100) String reference) {}
    public record SupplierPaymentResponse(Long id,Long supplierId,Long purchaseId,BigDecimal amount,
        PaymentMethod method,LocalDate paidOn,String reference) {}
}