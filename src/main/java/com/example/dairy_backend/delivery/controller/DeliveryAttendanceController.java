package com.example.dairy_backend.delivery.controller;

import com.example.dairy_backend.common.security.CurrentUser;
import com.example.dairy_backend.delivery.dto.DeliveryAttendanceDtos.*;
import com.example.dairy_backend.delivery.service.DeliveryAttendanceService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/delivery/attendance")
@PreAuthorize("hasRole('DELIVERY_PARTNER')")
@RequiredArgsConstructor
public class DeliveryAttendanceController {
    private final DeliveryAttendanceService attendanceService;

    @PostMapping("/check-in")
    public AttendanceResponse checkIn(@Valid @RequestBody(required = false) AttendanceActionRequest req,
                                      @AuthenticationPrincipal CurrentUser user) {
        return attendanceService.checkIn(user.userId(), req);
    }

    @PostMapping("/check-out")
    public AttendanceResponse checkOut(@Valid @RequestBody(required = false) AttendanceActionRequest req,
                                       @AuthenticationPrincipal CurrentUser user) {
        return attendanceService.checkOut(user.userId(), req);
    }

    @GetMapping("/today")
    public AttendanceResponse today(@AuthenticationPrincipal CurrentUser user) {
        return attendanceService.today(user.userId());
    }
}