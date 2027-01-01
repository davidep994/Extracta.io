package com.davidepinna.extracta.dto;

import com.davidepinna.extracta.model.UserAccount;
import com.davidepinna.extracta.model.UserRole;

public record UserResponse(
        Long id,
        Long companyId,
        String companyName,
        String displayName,
        String email,
        UserRole role,
        boolean enabled
) {
    public static UserResponse from(UserAccount user) {
        return new UserResponse(
                user.getId(),
                user.getCompany().getId(),
                user.getCompany().getName(),
                user.getDisplayName(),
                user.getEmail(),
                user.getRole(),
                user.isEnabled());
    }
}
