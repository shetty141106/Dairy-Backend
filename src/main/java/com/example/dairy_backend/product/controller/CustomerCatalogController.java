package com.example.dairy_backend.product.controller;

import com.example.dairy_backend.product.dto.ProductDtos.*;
import com.example.dairy_backend.product.service.ProductService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/customer/catalog")
@PreAuthorize("hasRole('CUSTOMER')")
@RequiredArgsConstructor
public class CustomerCatalogController {

    private final ProductService productService;

    @GetMapping("/categories")
    public List<CategoryResponse> categories() {
        return productService.listCategories(true);
    }

    @GetMapping("/products")
    public List<ProductResponse> products(@RequestParam(required = false) Long categoryId) {
        return productService.listProducts(categoryId, true);
    }

    @GetMapping("/products/{id}")
    public ProductResponse product(@PathVariable Long id) {
        return productService.getProduct(id);
    }
}