package com.example.dairy_backend.delivery.repository;

import com.example.dairy_backend.delivery.entity.DeliveryProof;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface DeliveryProofRepository extends JpaRepository<DeliveryProof, Long> {
    List<DeliveryProof> findByStopIdOrderByCapturedAtDesc(Long stopId);
}