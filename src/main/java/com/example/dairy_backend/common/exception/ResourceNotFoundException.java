package com.example.dairy_backend.common.exception;

import com.example.dairy_backend.common.exception.BusinessException;
import com.example.dairy_backend.common.exception.ErrorCode;

public class ResourceNotFoundException extends BusinessException {
    public ResourceNotFoundException(String message) {
        super(ErrorCode.NOT_FOUND, message);
    }
}