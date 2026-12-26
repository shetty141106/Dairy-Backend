package com.example.dairy_backend.product.service;

import com.example.dairy_backend.branch.entity.ActiveStatus;
import com.example.dairy_backend.common.exception.BusinessException;
import com.example.dairy_backend.common.exception.ErrorCode;
import com.example.dairy_backend.common.exception.ResourceNotFoundException;
import com.example.dairy_backend.product.dto.ProductDtos.*;
import com.example.dairy_backend.product.entity.*;
import com.example.dairy_backend.product.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

@Service
@RequiredArgsConstructor
public class ProductService {

    private final CategoryRepository categoryRepo;
    private final ProductRepository productRepo;
    private final ProductVariantRepository variantRepo;
    private final PriceHistoryRepository priceHistoryRepo;

    // --- Categories ---
    @Transactional(readOnly = true)
    public List<CategoryResponse> listCategories(boolean onlyActive) {
        return categoryRepo.findAll().stream()
                .filter(c -> !onlyActive || c.getStatus() == ActiveStatus.ACTIVE)
                .map(this::toCategoryResponse)
                .toList();
    }

    @Transactional
    public CategoryResponse createCategory(CategoryRequest req) {
        Category c = new Category();
        c.setName(req.name().trim());
        c.setParentId(req.parentId());
        c.setSortOrder(req.sortOrder());
        c.setImageUrl(req.imageUrl());
        return toCategoryResponse(categoryRepo.save(c));
    }

    @Transactional
    public CategoryResponse updateCategory(Long id, CategoryRequest req) {
        Category c = findCategory(id);
        c.setName(req.name().trim());
        c.setParentId(req.parentId());
        c.setSortOrder(req.sortOrder());
        c.setImageUrl(req.imageUrl());
        return toCategoryResponse(categoryRepo.save(c));
    }

    @Transactional
    public void deactivateCategory(Long id) {
        Category c = findCategory(id);
        c.setStatus(ActiveStatus.INACTIVE);
        categoryRepo.save(c);
    }

    // --- Products ---
    @Transactional(readOnly = true)
    public List<ProductResponse> listProducts(Long categoryId, boolean onlyActive) {
        List<Product> products = categoryId != null
                ? productRepo.findByCategoryId(categoryId)
                : productRepo.findAll();
        return products.stream()
                .filter(p -> !onlyActive || p.getStatus() == ActiveStatus.ACTIVE)
                .map(this::toProductResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public ProductResponse getProduct(Long id) {
        return toProductResponse(findProduct(id));
    }

    @Transactional
    public ProductResponse createProduct(ProductRequest req) {
        Product p = new Product();
        p.setCategory(findCategory(req.categoryId()));
        p.setName(req.name().trim());
        p.setDescription(req.description());
        p.setProductType(req.productType());
        p.setSubscribable(req.isSubscribable());
        p.setTracksExpiry(req.tracksExpiry());

        p = productRepo.save(p);

        if (req.variants() != null) {
            for (VariantRequest vr : req.variants()) {
                addVariantInternal(p, vr);
            }
        }
        return toProductResponse(productRepo.findById(p.getId()).orElseThrow());
    }

    @Transactional
    public ProductResponse updateProduct(Long id, ProductRequest req) {
        Product p = findProduct(id);
        p.setCategory(findCategory(req.categoryId()));
        p.setName(req.name().trim());
        p.setDescription(req.description());
        p.setProductType(req.productType());
        p.setSubscribable(req.isSubscribable());
        p.setTracksExpiry(req.tracksExpiry());
        return toProductResponse(productRepo.save(p));
    }

    @Transactional
    public ProductResponse updateProductStatus(Long id, ActiveStatus status) {
        Product p = findProduct(id);
        p.setStatus(status);
        return toProductResponse(productRepo.save(p));
    }

    // --- Variants & Pricing ---
    @Transactional
    public VariantResponse addVariant(Long productId, VariantRequest req) {
        return toVariantResponse(addVariantInternal(findProduct(productId), req));
    }

    @Transactional
    public VariantResponse updateVariant(Long variantId, VariantRequest req) {
        ProductVariant v = findVariant(variantId);
        v.setPackSize(req.packSize().trim());
        v.setUnit(req.unit());
        v.setMrp(req.mrp());
        v.setSellingPrice(req.sellingPrice());
        v.setTaxPercent(req.taxPercent() != null ? req.taxPercent() : BigDecimal.ZERO);
        v.setHsnCode(req.hsnCode());
        if (req.lowStockThreshold() != null) {
            v.setLowStockThreshold(req.lowStockThreshold());
        }
        return toVariantResponse(variantRepo.save(v));
    }

    @Transactional
    public VariantResponse updatePrice(Long variantId, PriceUpdateRequest req, Long actorUserId) {
        ProductVariant v = findVariant(variantId);
        v.setSellingPrice(req.sellingPrice());
        variantRepo.save(v);

        PriceHistory ph = new PriceHistory();
        ph.setVariant(v);
        ph.setPrice(req.sellingPrice());
        ph.setEffectiveFrom(req.effectiveFrom() != null ? req.effectiveFrom() : Instant.now());
        ph.setCreatedBy(actorUserId);
        priceHistoryRepo.save(ph);

        return toVariantResponse(v);
    }

    @Transactional
    public VariantResponse updateAvailability(Long variantId, boolean available) {
        ProductVariant v = findVariant(variantId);
        v.setAvailable(available);
        return toVariantResponse(variantRepo.save(v));
    }

    @Transactional(readOnly = true)
    public List<PriceHistoryResponse> getPriceHistory(Long variantId) {
        return priceHistoryRepo.findByVariantIdOrderByEffectiveFromDesc(variantId).stream()
                .map(ph -> new PriceHistoryResponse(
                        ph.getId(), ph.getVariant().getId(), ph.getPrice(), ph.getEffectiveFrom()))
                .toList();
    }

    // --- Helpers ---
    private ProductVariant addVariantInternal(Product product, VariantRequest req) {
        String sku = req.sku().trim().toUpperCase();
        if (variantRepo.existsBySku(sku)) {
            throw new BusinessException(ErrorCode.DUPLICATE_SKU);
        }
        ProductVariant v = new ProductVariant();
        v.setProduct(product);
        v.setSku(sku);
        v.setPackSize(req.packSize().trim());
        v.setUnit(req.unit());
        v.setMrp(req.mrp());
        v.setSellingPrice(req.sellingPrice());
        v.setTaxPercent(req.taxPercent() != null ? req.taxPercent() : BigDecimal.ZERO);
        v.setHsnCode(req.hsnCode());
        if (req.lowStockThreshold() != null) {
            v.setLowStockThreshold(req.lowStockThreshold());
        }
        v = variantRepo.save(v);

        PriceHistory ph = new PriceHistory();
        ph.setVariant(v);
        ph.setPrice(v.getSellingPrice());
        ph.setEffectiveFrom(Instant.now());
        priceHistoryRepo.save(ph);

        return v;
    }

    public ProductVariant findVariant(Long id) {
        return variantRepo.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Product variant not found"));
    }

    private Category findCategory(Long id) {
        return categoryRepo.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Category not found"));
    }

    private Product findProduct(Long id) {
        return productRepo.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Product not found"));
    }

    private CategoryResponse toCategoryResponse(Category c) {
        return new CategoryResponse(c.getId(), c.getName(), c.getParentId(),
                c.getSortOrder(), c.getStatus(), c.getImageUrl());
    }

    private VariantResponse toVariantResponse(ProductVariant v) {
        return new VariantResponse(v.getId(), v.getProduct().getId(), v.getSku(),
                v.getPackSize(), v.getUnit(), v.getMrp(), v.getSellingPrice(),
                v.getTaxPercent(), v.getHsnCode(), v.getLowStockThreshold(),
                v.isAvailable(), v.getStatus());
    }

    private ProductResponse toProductResponse(Product p) {
        return new ProductResponse(
                p.getId(),
                p.getCategory().getId(),
                p.getCategory().getName(),
                p.getName(),
                p.getDescription(),
                p.getProductType(),
                p.isSubscribable(),
                p.isTracksExpiry(),
                p.getStatus(),
                p.getVariants().stream().map(this::toVariantResponse).toList(),
                p.getImages().stream().map(ProductImage::getUrl).toList()
        );
    }
}