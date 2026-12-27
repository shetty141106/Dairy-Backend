package com.example.dairy_backend.order.dto;

import com.example.dairy_backend.order.entity.*;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

public final class OrderDtos {
    private OrderDtos() {}

    public record OrderItemRequest(
            @NotNull Long variantId,
            @NotNull @DecimalMin("0.001") BigDecimal quantity
    ) {}

    public record PlaceOrderRequest(
            @NotNull Long addressId,
            @NotNull LocalDate deliveryDate,
            @NotNull Long slotId,
            PaymentMode paymentMode,
            @NotEmpty @Valid List<OrderItemRequest> items
    ) {}

    public record AdminCreateOrderRequest(
            @NotNull Long customerId,
            @NotNull Long addressId,
            @NotNull LocalDate deliveryDate,
            @NotNull Long slotId,
            PaymentMode paymentMode,
            boolean allowShortage,
            @NotEmpty @Valid List<OrderItemRequest> items
    ) {}

    public record CancelOrderRequest(String reason) {}

    public record StatusChangeRequest(
            @NotNull OrderStatus status,
            String reason
    ) {}

    public record OrderItemResponse(
            Long id,
            Long variantId,
            String productNameSnapshot,
            BigDecimal quantity,
            BigDecimal unitPrice,
            BigDecimal taxPercent,
            BigDecimal lineTotal,
            BigDecimal deliveredQty
    ) {}

    public record OrderResponse(
            Long id,
            String orderNo,
            Long branchId,
            Long customerId,
            Long addressId,
            String addressSnapshot,
            OrderType orderType,
            Long subscriptionId,
            LocalDate deliveryDate,
            Long slotId,
            OrderStatus status,
            PaymentStatus paymentStatus,
            PaymentMode paymentMode,
            BigDecimal subtotal,
            BigDecimal taxAmount,
            BigDecimal deliveryFee,
            BigDecimal discount,
            BigDecimal totalAmount,
            boolean stockShortage,
            PlacedVia placedVia,
            Long version,
            List<OrderItemResponse> items
    ) {}

    public record OrderHistoryResponse(
            Long id,
            OrderStatus fromStatus,
            OrderStatus toStatus,
            String reason,
            Long changedBy,
            Instant changedAt
    ) {}
}