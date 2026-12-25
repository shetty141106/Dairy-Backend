package com.example.dairy_backend.product.repository;

import com.example.dairy_backend.product.entity.PriceHistory;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface PriceHistoryRepository extends JpaRepository<PriceHistory, Long> {
    List<PriceHistory> findByVariantIdOrderByEffectiveFromDesc(Long variantId);
}