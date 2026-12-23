package com.example.dairy_backend.common.exception;

import org.springframework.http.HttpStatus;

public enum ErrorCode {
    VALIDATION_ERROR(HttpStatus.BAD_REQUEST, "Validation failed"),
    UNAUTHORIZED(HttpStatus.UNAUTHORIZED, "Authentication required"),
    FORBIDDEN(HttpStatus.FORBIDDEN, "Access denied"),
    NOT_FOUND(HttpStatus.NOT_FOUND, "Resource not found"),
    CONFLICT(HttpStatus.CONFLICT, "Conflict or stale version"),
    INVALID_STATE_TRANSITION(HttpStatus.CONFLICT, "Invalid status transition"),
    ORDER_CUTOFF_PASSED(HttpStatus.UNPROCESSABLE_ENTITY, "Order cut-off time has passed"),
    INSUFFICIENT_STOCK(HttpStatus.UNPROCESSABLE_ENTITY, "Insufficient stock available"),
    INVALID_OTP(HttpStatus.UNPROCESSABLE_ENTITY, "Invalid or expired OTP"),
    DUPLICATE_SKU(HttpStatus.CONFLICT, "SKU already exists"),
    INTERNAL_ERROR(HttpStatus.INTERNAL_SERVER_ERROR, "Unexpected server error");

    private final HttpStatus status;
    private final String defaultMessage;

    ErrorCode(HttpStatus status, String defaultMessage) {
        this.status = status;
        this.defaultMessage = defaultMessage;
    }

    public HttpStatus status() { return status; }
    public String defaultMessage() { return defaultMessage; }
}