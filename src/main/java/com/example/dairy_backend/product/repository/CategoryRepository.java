package com.example.dairy_backend.product.repository;

import com.example.dairy_backend.product.entity.Category;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CategoryRepository extends JpaRepository<Category, Long> {
}