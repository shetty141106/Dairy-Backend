package com.example.dairy_backend.common.security;

import java.util.Set;

public record CurrentUser(
        Long userId,
        Set<String> roles,
        Set<String> permissions
) {}