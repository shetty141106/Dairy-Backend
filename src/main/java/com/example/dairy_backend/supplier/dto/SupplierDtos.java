package com.example.dairy_backend.supplier.dto;

import com.example.dairy_backend.branch.entity.ActiveStatus;
import com.example.dairy_backend.supplier.entity.Supplier.SupplierType;
import jakarta.validation.constraints.*;
public final class SupplierDtos {
    private SupplierDtos() {}
    public record SupplierRequest(@NotBlank @Size(max=150) String name,
        @NotBlank @Pattern(regexp="^[+0-9][0-9 +()-]{7,19}$") String phone,
        @Email @Size(max=150) String email, String address, @Size(max=30) String gstNo,
        @NotNull SupplierType supplierType) {}
    public record SupplierStatusRequest(@NotNull ActiveStatus status) {}
    public record SupplierResponse(Long id,String name,String phone,String email,String address,
        String gstNo,SupplierType supplierType,ActiveStatus status) {}
}