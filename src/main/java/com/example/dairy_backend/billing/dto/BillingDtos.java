package com.example.dairy_backend.billing.dto;

import com.example.dairy_backend.billing.entity.*;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

public final class BillingDtos {
    private BillingDtos() {}

    public record ManualPaymentRequest(
            @NotNull Long customerId,
            Long orderId,
            Long invoiceId,
            @NotNull PaymentPurpose purpose,
            @NotNull PaymentMethod method,
            @NotNull PaymentChannel channel,
            @NotNull @DecimalMin("0.01") BigDecimal amount,
            String idempotencyKey
    ) {}

    public record RefundRequest(
            @NotNull @DecimalMin("0.01") BigDecimal amount,
            @NotBlank String reason
    ) {}

    public record AdjustmentRequest(
            @NotNull Long customerId,
            @NotNull BigDecimal amount,    // positive = owes more, negative = credit
            @NotBlank String description
    ) {}

    public record GenerateInvoiceRequest(
            @NotNull Long customerId,
            @NotNull LocalDate periodFrom,
            @NotNull LocalDate periodTo,
            LocalDate dueDate
    ) {}

    public record LedgerEntryResponse(
            Long id,
            Long customerId,
            LedgerEntryType entryType,
            BigDecimal amount,
            String referenceType,
            Long referenceId,
            String description,
            Instant createdAt
    ) {}

    public record WalletSummaryResponse(
            Long customerId,
            BigDecimal balance,            // +ve = dues owed, -ve = wallet credit
            BigDecimal outstandingDues,
            BigDecimal walletCredit
    ) {}

    public record PaymentResponse(
            Long id,
            String paymentNo,
            Long customerId,
            PaymentPurpose purpose,
            PaymentMethod method,
            PaymentChannel channel,
            BigDecimal amount,
            PaymentTxnStatus status,
            Instant collectedAt
    ) {}

    public record RefundResponse(
            Long id,
            String refundNo,
            Long paymentId,
            BigDecimal amount,
            String reason,
            String status,
            Instant createdAt
    ) {}

    public record InvoiceItemResponse(
            Long id,
            Long orderId,
            String description,
            BigDecimal quantity,
            BigDecimal rate,
            BigDecimal taxAmount,
            BigDecimal lineTotal
    ) {}

    public record InvoiceResponse(
            Long id,
            String invoiceNo,
            Long customerId,
            LocalDate periodFrom,
            LocalDate periodTo,
            BigDecimal subtotal,
            BigDecimal taxAmount,
            BigDecimal totalAmount,
            InvoiceStatus status,
            LocalDate issuedOn,
            LocalDate dueDate,
            List<InvoiceItemResponse> items
    ) {}
}