package com.davidepinna.extracta.dto;

import com.davidepinna.extracta.model.UserRole;

public record AuthResponse(
        String token,
        Long userId,
        Long companyId,
        String companyName,
        String displayName,
        String email,
        UserRole role
) {}
