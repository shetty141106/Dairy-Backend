package com.example.dairy_backend.branch.dto;

import com.example.dairy_backend.branch.entity.ActiveStatus;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.time.LocalTime;
import java.util.Map;

public final class BranchDtos {
    private BranchDtos() {}

    public record BranchRequest(
            @NotBlank String code,
            @NotBlank String name,
            String address,
            String phone,
            boolean isDefault
    ) {}

    public record BranchResponse(
            Long id, String code, String name, String address,
            String phone, ActiveStatus status, boolean isDefault
    ) {}

    public record StatusRequest(@NotNull ActiveStatus status) {}

    public record DeliveryAreaRequest(
            @NotNull Long branchId,
            @NotBlank String name,
            @NotNull String[] pincodes
    ) {}

    public record DeliveryAreaResponse(
            Long id, Long branchId, String name, String[] pincodes, ActiveStatus status
    ) {}

    public record DeliverySlotRequest(
            @NotNull Long branchId,
            @NotBlank String name,
            @NotNull LocalTime startTime,
            @NotNull LocalTime endTime,
            @NotNull LocalTime cutoffTime,
            @Min(0) @Max(1) int cutoffDaysBefore
    ) {}

    public record DeliverySlotResponse(
            Long id, Long branchId, String name, LocalTime startTime,
            LocalTime endTime, LocalTime cutoffTime, int cutoffDaysBefore, ActiveStatus status
    ) {}

    public record FailureReasonRequest(
            @NotBlank String code,
            @NotBlank String label,
            boolean requiresPhoto,
            boolean rescheduleAllowed
    ) {}

    public record FailureReasonResponse(
            Long id, String code, String label, boolean requiresPhoto,
            boolean rescheduleAllowed, ActiveStatus status
    ) {}

    public record SettingsUpdateRequest(
            Long branchId,
            @NotNull Map<String, String> settings
    ) {}
}