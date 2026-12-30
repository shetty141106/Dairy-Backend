package com.example.dairy_backend.delivery.repository;

import com.example.dairy_backend.delivery.entity.DeliveryPartnerAttendance;
import org.springframework.data.jpa.repository.JpaRepository;
import java.time.LocalDate;
import java.util.Optional;

public interface DeliveryPartnerAttendanceRepository extends JpaRepository<DeliveryPartnerAttendance, Long> {
    Optional<DeliveryPartnerAttendance> findByPartnerIdAndAttendanceDate(Long partnerId, LocalDate attendanceDate);
}