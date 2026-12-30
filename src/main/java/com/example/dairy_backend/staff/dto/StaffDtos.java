package com.example.dairy_backend.staff.dto;

import com.example.dairy_backend.user.entity.UserStatus;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;
import java.util.Set;

public final class StaffDtos {
    private StaffDtos() {}

    public record CreateStaffRequest(
            @NotBlank @Size(max = 150) String fullName,
            @NotBlank @Pattern(regexp = "^[6-9]\\d{9}$", message = "Enter a valid 10-digit mobile number")
            String phone,
            @Email @Size(max = 150) String email,
            @NotNull Long branchId,
            @Size(max = 100) String designation,
            LocalDate joinedOn,
            String notes
    ) {}

    public record UpdateStaffRequest(
            @NotBlank @Size(max = 150) String fullName,
            @Email @Size(max = 150) String email,
            @Size(max = 100) String designation,
            LocalDate joinedOn,
            String notes
    ) {}

    public record StaffStatusRequest(@NotNull UserStatus status) {}

    public record StaffBranchRequest(@NotNull Long branchId) {}

    public record StaffRolesRequest(@NotEmpty Set<@NotBlank String> roleCodes) {}

    public record StaffResponse(
            Long userId,
            String fullName,
            String phone,
            String email,
            UserStatus status,
            Long branchId,
            String branchName,
            String designation,
            LocalDate joinedOn,
            String notes,
            Set<String> roles
    ) {}
}
