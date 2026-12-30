package com.example.dairy_backend.delivery.dto;

import com.example.dairy_backend.delivery.entity.DeliveryPartnerStatus;
import com.example.dairy_backend.user.entity.UserStatus;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.util.Set;

public final class DeliveryPartnerDtos {
    private DeliveryPartnerDtos() {}

    public record CreateDeliveryPartnerRequest(
            @NotBlank @Size(max = 150) String fullName,
            @NotBlank
            @Pattern(regexp = "^[6-9]\\d{9}$", message = "Enter a valid 10-digit mobile number")
            String phone,
            @Email @Size(max = 150) String email,
            @NotNull Long branchId,
            @Size(max = 30) String vehicleNo,
            @Size(max = 50) String licenseNo,
            Set<@NotNull Long> areaIds
    ) {}

    public record UpdateDeliveryPartnerRequest(
            @NotBlank @Size(max = 150) String fullName,
            @Email @Size(max = 150) String email,
            @Size(max = 30) String vehicleNo,
            @Size(max = 50) String licenseNo
    ) {}

    public record DeliveryPartnerStatusRequest(@NotNull DeliveryPartnerStatus status) {}

    public record DeliveryPartnerBranchRequest(@NotNull Long branchId) {}

    public record DeliveryPartnerAreasRequest(Set<@NotNull Long> areaIds) {}

    public record DeliveryAreaSummary(Long id, String name) {}

    public record DeliveryPartnerResponse(
            Long userId,
            String fullName,
            String phone,
            String email,
            UserStatus accountStatus,
            DeliveryPartnerStatus partnerStatus,
            Long branchId,
            String branchName,
            String vehicleNo,
            String licenseNo,
            Set<DeliveryAreaSummary> areas
    ) {}
}
