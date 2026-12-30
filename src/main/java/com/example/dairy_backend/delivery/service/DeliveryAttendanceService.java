package com.example.dairy_backend.delivery.service;

import com.example.dairy_backend.common.exception.BusinessException;
import com.example.dairy_backend.common.exception.ErrorCode;
import com.example.dairy_backend.delivery.dto.DeliveryAttendanceDtos.*;
import com.example.dairy_backend.delivery.entity.DeliveryPartnerAttendance;
import com.example.dairy_backend.delivery.repository.DeliveryPartnerAttendanceRepository;
import com.example.dairy_backend.delivery.repository.DeliveryPartnerRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;

@Service
@RequiredArgsConstructor
public class DeliveryAttendanceService {
    private static final ZoneId BUSINESS_ZONE = ZoneId.of("Asia/Kolkata");
    private final DeliveryPartnerAttendanceRepository attendanceRepo;
    private final DeliveryPartnerRepository partnerRepo;

    @Transactional
    public AttendanceResponse checkIn(Long partnerId, AttendanceActionRequest req) {
        var partner = partnerRepo.findById(partnerId)
                .orElseThrow(() -> new BusinessException(ErrorCode.NOT_FOUND, "Delivery partner profile not found"));
        LocalDate today = LocalDate.now(BUSINESS_ZONE);
        if (attendanceRepo.findByPartnerIdAndAttendanceDate(partnerId, today).isPresent()) {
            throw new BusinessException(ErrorCode.INVALID_STATE_TRANSITION, "Attendance is already marked for today");
        }
        DeliveryPartnerAttendance attendance = new DeliveryPartnerAttendance();
        attendance.setPartnerId(partnerId);
        attendance.setBranchId(partner.getBranch().getId());
        attendance.setAttendanceDate(today);
        attendance.setCheckInAt(Instant.now());
        if (req != null) {
            attendance.setCheckInLat(req.latitude());
            attendance.setCheckInLng(req.longitude());
        }
        return toResponse(attendanceRepo.save(attendance));
    }

    @Transactional
    public AttendanceResponse checkOut(Long partnerId, AttendanceActionRequest req) {
        LocalDate today = LocalDate.now(BUSINESS_ZONE);
        DeliveryPartnerAttendance attendance = attendanceRepo.findByPartnerIdAndAttendanceDate(partnerId, today)
                .orElseThrow(() -> new BusinessException(ErrorCode.INVALID_STATE_TRANSITION, "Check in before checking out"));
        if (attendance.getCheckOutAt() != null) {
            throw new BusinessException(ErrorCode.INVALID_STATE_TRANSITION, "Attendance is already checked out");
        }
        attendance.setCheckOutAt(Instant.now());
        if (req != null) {
            attendance.setCheckOutLat(req.latitude());
            attendance.setCheckOutLng(req.longitude());
        }
        return toResponse(attendanceRepo.save(attendance));
    }

    @Transactional(readOnly = true)
    public AttendanceResponse today(Long partnerId) {
        return attendanceRepo.findByPartnerIdAndAttendanceDate(partnerId, LocalDate.now(BUSINESS_ZONE))
                .map(this::toResponse).orElse(null);
    }

    private AttendanceResponse toResponse(DeliveryPartnerAttendance a) {
        return new AttendanceResponse(a.getId(), a.getPartnerId(), a.getBranchId(), a.getAttendanceDate(),
                a.getCheckInAt(), a.getCheckOutAt(), a.getCheckInLat(), a.getCheckInLng(),
                a.getCheckOutLat(), a.getCheckOutLng());
    }
}