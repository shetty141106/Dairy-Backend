package com.example.dairy_backend.product.dto;

import com.example.dairy_backend.branch.entity.ActiveStatus;
import com.example.dairy_backend.product.entity.ProductType;
import com.example.dairy_backend.product.entity.UnitType;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public final class ProductDtos {
    private ProductDtos() {}

    public record CategoryRequest(
            @NotBlank String name,
            Long parentId,
            int sortOrder,
            String imageUrl
    ) {}

    public record CategoryResponse(
            Long id, String name, Long parentId, int sortOrder,
            ActiveStatus status, String imageUrl
    ) {}

    public record VariantRequest(
            @NotBlank String sku,
            @NotBlank String packSize,
            @NotNull UnitType unit,
            @NotNull @DecimalMin("0.01") BigDecimal mrp,
            @NotNull @DecimalMin("0.01") BigDecimal sellingPrice,
            @DecimalMin("0.00") BigDecimal taxPercent,
            String hsnCode,
            BigDecimal lowStockThreshold
    ) {}

    public record VariantResponse(
            Long id, Long productId, String sku, String packSize, UnitType unit,
            BigDecimal mrp, BigDecimal sellingPrice, BigDecimal taxPercent,
            String hsnCode, BigDecimal lowStockThreshold, boolean isAvailable, ActiveStatus status
    ) {}

    public record PriceUpdateRequest(
            @NotNull @DecimalMin("0.01") BigDecimal sellingPrice,
            Instant effectiveFrom
    ) {}

    public record AvailabilityRequest(@NotNull Boolean isAvailable) {}

    public record PriceHistoryResponse(
            Long id, Long variantId, BigDecimal price, Instant effectiveFrom
    ) {}

    public record ProductRequest(
            @NotNull Long categoryId,
            @NotBlank String name,
            String description,
            @NotNull ProductType productType,
            boolean isSubscribable,
            boolean tracksExpiry,
            @Valid List<VariantRequest> variants
    ) {}

    public record ProductResponse(
            Long id, Long categoryId, String categoryName, String name, String description,
            ProductType productType, boolean isSubscribable, boolean tracksExpiry,
            ActiveStatus status, List<VariantResponse> variants, List<String> imageUrls
    ) {}

    public record StatusRequest(@NotNull ActiveStatus status) {}
}