package com.example.dairy_backend.product.controller;

import com.example.dairy_backend.common.security.CurrentUser;
import com.example.dairy_backend.product.dto.ProductDtos.*;
import com.example.dairy_backend.product.service.ProductService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/admin")
@RequiredArgsConstructor
public class ProductAdminController {

    private final ProductService productService;

    // Categories
    @GetMapping("/categories")
    @PreAuthorize("hasAnyRole('OWNER', 'ADMIN')")
    public List<CategoryResponse> listCategories() {
        return productService.listCategories(false);
    }

    @PostMapping("/categories")
    @PreAuthorize("hasAnyRole('OWNER', 'ADMIN')")
    @ResponseStatus(HttpStatus.CREATED)
    public CategoryResponse createCategory(@Valid @RequestBody CategoryRequest req) {
        return productService.createCategory(req);
    }

    @PutMapping("/categories/{id}")
    @PreAuthorize("hasAnyRole('OWNER', 'ADMIN')")
    public CategoryResponse updateCategory(@PathVariable Long id, @Valid @RequestBody CategoryRequest req) {
        return productService.updateCategory(id, req);
    }

    @DeleteMapping("/categories/{id}")
    @PreAuthorize("hasAnyRole('OWNER', 'ADMIN')")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deactivateCategory(@PathVariable Long id) {
        productService.deactivateCategory(id);
    }

    // Products
    @GetMapping("/products")
    @PreAuthorize("hasAnyRole('OWNER', 'ADMIN', 'BRANCH_MANAGER')")
    public List<ProductResponse> listProducts(@RequestParam(required = false) Long categoryId) {
        return productService.listProducts(categoryId, false);
    }

    @PostMapping("/products")
    @PreAuthorize("hasAnyRole('OWNER', 'ADMIN')")
    @ResponseStatus(HttpStatus.CREATED)
    public ProductResponse createProduct(@Valid @RequestBody ProductRequest req) {
        return productService.createProduct(req);
    }

    @GetMapping("/products/{id}")
    @PreAuthorize("hasAnyRole('OWNER', 'ADMIN', 'BRANCH_MANAGER')")
    public ProductResponse getProduct(@PathVariable Long id) {
        return productService.getProduct(id);
    }

    @PutMapping("/products/{id}")
    @PreAuthorize("hasAnyRole('OWNER', 'ADMIN')")
    public ProductResponse updateProduct(@PathVariable Long id, @Valid @RequestBody ProductRequest req) {
        return productService.updateProduct(id, req);
    }

    @PatchMapping("/products/{id}/status")
    @PreAuthorize("hasAnyRole('OWNER', 'ADMIN')")
    public ProductResponse updateProductStatus(@PathVariable Long id, @Valid @RequestBody StatusRequest req) {
        return productService.updateProductStatus(id, req.status());
    }

    // Variants & Pricing
    @PostMapping("/products/{id}/variants")
    @PreAuthorize("hasAnyRole('OWNER', 'ADMIN')")
    @ResponseStatus(HttpStatus.CREATED)
    public VariantResponse addVariant(@PathVariable Long id, @Valid @RequestBody VariantRequest req) {
        return productService.addVariant(id, req);
    }

    @PutMapping("/products/variants/{variantId}")
    @PreAuthorize("hasAnyRole('OWNER', 'ADMIN')")
    public VariantResponse updateVariant(@PathVariable Long variantId, @Valid @RequestBody VariantRequest req) {
        return productService.updateVariant(variantId, req);
    }

    @PatchMapping("/products/variants/{variantId}/price")
    @PreAuthorize("hasAnyRole('OWNER', 'ADMIN')")
    public VariantResponse updatePrice(@PathVariable Long variantId,
                                       @Valid @RequestBody PriceUpdateRequest req,
                                       @AuthenticationPrincipal CurrentUser user) {
        return productService.updatePrice(variantId, req, user.userId());
    }

    @PatchMapping("/products/variants/{variantId}/availability")
    @PreAuthorize("hasAnyRole('OWNER', 'ADMIN', 'BRANCH_MANAGER')")
    public VariantResponse updateAvailability(@PathVariable Long variantId,
                                              @Valid @RequestBody AvailabilityRequest req) {
        return productService.updateAvailability(variantId, req.isAvailable());
    }

    @GetMapping("/products/variants/{variantId}/price-history")
    @PreAuthorize("hasAnyRole('OWNER', 'ADMIN', 'BRANCH_MANAGER')")
    public List<PriceHistoryResponse> priceHistory(@PathVariable Long variantId) {
        return productService.getPriceHistory(variantId);
    }
}