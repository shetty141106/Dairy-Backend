package com.example.dairy_backend.customer.dto;

import com.example.dairy_backend.branch.entity.ActiveStatus;
import com.example.dairy_backend.customer.entity.BillingMode;
import com.example.dairy_backend.customer.entity.CustomerStatus;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

import java.math.BigDecimal;
import java.time.LocalDate;

public final class CustomerDtos {
    private CustomerDtos() {}

    public record CreateCustomerRequest(
            @NotBlank String fullName,
            @NotBlank @Pattern(regexp = "^[6-9]\\d{9}$", message = "Enter a valid 10-digit mobile number")
            String phone,
            String email,
            @NotNull Long branchId,
            BillingMode billingMode,
            String notes
    ) {}

    public record UpdateCustomerRequest(
            @NotBlank String fullName,
            String email,
            BillingMode billingMode,
            String notes
    ) {}

    public record UpdateSelfProfileRequest(
            @NotBlank String fullName,
            String email
    ) {}

    public record StatusRequest(@NotNull CustomerStatus status) {}

    public record CustomerResponse(
            Long userId,
            String customerCode,
            String fullName,
            String phone,
            String email,
            Long branchId,
            BillingMode billingMode,
            CustomerStatus status,
            String notes,
            LocalDate joinedOn
    ) {}

    public record AddressRequest(
            @NotBlank String label,
            @NotBlank String line1,
            String line2,
            String landmark,
            @NotBlank String city,
            @NotBlank @Pattern(regexp = "^\\d{6}$", message = "Enter a valid 6-digit pincode")
            String pincode,
            BigDecimal latitude,
            BigDecimal longitude,
            Long deliveryAreaId,
            String contactName,
            String contactPhone,
            boolean isDefault
    ) {}

    public record AddressResponse(
            Long id,
            Long customerId,
            String label,
            String line1,
            String line2,
            String landmark,
            String city,
            String pincode,
            BigDecimal latitude,
            BigDecimal longitude,
            Long deliveryAreaId,
            String contactName,
            String contactPhone,
            boolean isDefault,
            ActiveStatus status
    ) {}
}