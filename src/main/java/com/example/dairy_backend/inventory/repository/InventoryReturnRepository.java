package com.example.dairy_backend.inventory.repository;

import com.example.dairy_backend.inventory.entity.InventoryReturn;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface InventoryReturnRepository extends JpaRepository<InventoryReturn, Long> {
    Optional<InventoryReturn> findByOrderItemId(Long orderItemId);
}
