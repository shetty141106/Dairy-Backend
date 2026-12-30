package com.example.dairy_backend.subscription.dto;

import com.example.dairy_backend.subscription.entity.JobRunStatus;
import com.example.dairy_backend.subscription.entity.ScheduleType;
import com.example.dairy_backend.subscription.entity.SubscriptionStatus;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

public final class SubscriptionDtos {
    private SubscriptionDtos() {}

    public record SubItemRequest(
            @NotNull Long variantId,
            @NotNull @DecimalMin("0.001") BigDecimal quantity
    ) {}

    public record CreateSubscriptionRequest(
            @NotNull Long addressId,
            @NotNull Long slotId,
            @NotNull ScheduleType scheduleType,
            List<Short> weekdays,           // 1=Mon .. 7=Sun (for WEEKDAYS)
            @NotNull LocalDate startDate,
            LocalDate endDate,
            @NotEmpty @Valid List<SubItemRequest> items
    ) {}

    public record UpdateSubscriptionItemRequest(
            @NotNull Long variantId,
            @NotNull @DecimalMin("0.001") BigDecimal quantity,
            @NotNull LocalDate effectiveFrom
    ) {}

    public record PauseRequest(
            @NotNull LocalDate pausedFrom,
            LocalDate pausedUntil
    ) {}

    public record SkipRequest(
            @NotNull LocalDate skipDate,
            String reason
    ) {}

    public record GenerateOrdersRequest(
            @NotNull LocalDate targetDate
    ) {}

    public record SubItemResponse(
            Long id,
            Long variantId,
            BigDecimal quantity,
            LocalDate effectiveFrom,
            LocalDate effectiveTo
    ) {}

    public record SubscriptionResponse(
            Long id,
            String subscriptionNo,
            Long customerId,
            Long addressId,
            Long slotId,
            ScheduleType scheduleType,
            Short[] weekdays,
            LocalDate startDate,
            LocalDate endDate,
            SubscriptionStatus status,
            LocalDate pausedFrom,
            LocalDate pausedUntil,
            LocalDate lastGeneratedDate,
            List<SubItemResponse> items
    ) {}

    public record JobRunResponse(
            Long id,
            String jobName,
            LocalDate targetDate,
            Instant startedAt,
            Instant finishedAt,
            JobRunStatus status,
            int generatedCount,
            int skippedCount,
            String errorMessage
    ) {}
}