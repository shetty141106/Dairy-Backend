package com.example.dairy_backend.delivery.dto;

import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

public final class DeliveryAttendanceDtos {
    private DeliveryAttendanceDtos() {}

    public record AttendanceActionRequest(BigDecimal latitude, BigDecimal longitude) {}
    public record AttendanceResponse(Long id, Long partnerId, Long branchId, LocalDate attendanceDate,
                                     Instant checkInAt, Instant checkOutAt,
                                     BigDecimal checkInLat, BigDecimal checkInLng,
                                     BigDecimal checkOutLat, BigDecimal checkOutLng) {}
}