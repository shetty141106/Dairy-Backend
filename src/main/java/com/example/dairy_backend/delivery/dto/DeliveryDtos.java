package com.example.dairy_backend.delivery.dto;

import com.example.dairy_backend.delivery.entity.DeliveryRunStatus;
import com.example.dairy_backend.delivery.entity.DeliveryStopStatus;
import com.example.dairy_backend.delivery.entity.ProofType;
import com.example.dairy_backend.order.dto.OrderDtos.OrderItemResponse;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

public final class DeliveryDtos {
    private DeliveryDtos() {}

    public record GenerateRunsRequest(
            @NotNull Long branchId,
            @NotNull LocalDate deliveryDate,
            @NotNull Long slotId
    ) {}

    public record AssignPartnerRequest(@NotNull Long partnerId) {}

    public record CompleteStopRequest(
            String otp,
            BigDecimal latitude,
            BigDecimal longitude
    ) {}

    public record RecordProofRequest(
            @NotNull ProofType proofType,
            @NotNull String fileUrl,
            BigDecimal latitude,
            BigDecimal longitude
    ) {}

    public record FailStopRequest(
            @NotNull Long failureReasonId,
            String note,
            BigDecimal latitude,
            BigDecimal longitude
    ) {}

    public record CashCollectionRequest(@NotNull @jakarta.validation.constraints.DecimalMin("0.01") BigDecimal amount) {}

    public record CloseRunRequest(@NotNull BigDecimal cashDeposited) {}

    public record FailureReasonOption(Long id, String code, String label, boolean requiresPhoto, boolean rescheduleAllowed) {}

    public record PickListItem(
            Long variantId,
            String sku,
            String productName,
            BigDecimal totalQty
    ) {}

    public record DeliveryAddressResponse(
            String label,
            String line1,
            String line2,
            String landmark,
            String city,
            String pincode,
            String contactName,
            String contactPhone
    ) {}

    public record DeliveryStopResponse(
            Long id,
            Long runId,
            Long orderId,
            String orderNo,
            int sequenceNo,
            DeliveryStopStatus status,
            ProofType proofType,
            String addressSnapshot,
            DeliveryAddressResponse deliveryAddress,
            BigDecimal orderTotal,
            String paymentMode,
            String paymentStatus,
            BigDecimal subtotal,
            BigDecimal taxAmount,
            BigDecimal deliveryFee,
            BigDecimal discount,
            List<OrderItemResponse> items,
            Instant deliveredAt,
            Long failureReasonId,
            String failureNote
    ) {}

    public record DeliveryRunResponse(
            Long id,
            String runNo,
            Long branchId,
            Long deliveryAreaId,
            LocalDate deliveryDate,
            Long slotId,
            Long deliveryPartnerId,
            DeliveryRunStatus status,
            BigDecimal cashExpected,
            BigDecimal cashDeposited,
            BigDecimal cashVariance,
            Instant startedAt,
            Instant completedAt,
            Instant closedAt,
            List<DeliveryStopResponse> stops
    ) {}
}