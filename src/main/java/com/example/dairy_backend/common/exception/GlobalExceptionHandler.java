package com.example.dairy_backend.common.exception;

import com.example.dairy_backend.common.dto.ApiError;
import com.example.dairy_backend.common.exception.ErrorCode;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.ResponseEntity;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.time.Instant;
import java.util.List;

@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(BusinessException.class)
    public ResponseEntity<ApiError> handleBusiness(BusinessException ex, HttpServletRequest req) {
        ErrorCode code = ex.getErrorCode();
        ApiError body = new ApiError(
                Instant.now(), code.status().value(), code.name(),
                ex.getMessage(), List.of(), req.getRequestURI()
        );
        return ResponseEntity.status(code.status()).body(body);
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiError> handleValidation(MethodArgumentNotValidException ex, HttpServletRequest req) {
        List<ApiError.FieldErrorDetail> details = ex.getBindingResult().getFieldErrors().stream()
                .map(err -> new ApiError.FieldErrorDetail(err.getField(), err.getDefaultMessage()))
                .toList();
        ErrorCode code = ErrorCode.VALIDATION_ERROR;
        ApiError body = new ApiError(
                Instant.now(), code.status().value(), code.name(),
                code.defaultMessage(), details, req.getRequestURI()
        );
        return ResponseEntity.status(code.status()).body(body);
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<ApiError> handleDataIntegrity(DataIntegrityViolationException ex, HttpServletRequest req) {
        ErrorCode code = ErrorCode.CONFLICT;
        ApiError body = new ApiError(
                Instant.now(), code.status().value(), code.name(),
                "The request conflicts with an existing record. Check the current state and retry if appropriate.",
                List.of(), req.getRequestURI()
        );
        return ResponseEntity.status(code.status()).body(body);
    }

    @ExceptionHandler(ObjectOptimisticLockingFailureException.class)
    public ResponseEntity<ApiError> handleOptimisticLock(HttpServletRequest req) {
        ErrorCode code = ErrorCode.CONFLICT;
        ApiError body = new ApiError(
                Instant.now(), code.status().value(), code.name(),
                "Record was updated by someone else. Refresh and retry.", List.of(), req.getRequestURI()
        );
        return ResponseEntity.status(code.status()).body(body);
    }
}