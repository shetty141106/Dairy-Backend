package com.example.dairy_backend.common.dto;

import java.time.Instant;
import java.util.List;

public record ApiError(
        Instant timestamp,
        int status,
        String code,
        String message,
        List<FieldErrorDetail> details,
        String path
) {
    public record FieldErrorDetail(String field, String message) {}
}