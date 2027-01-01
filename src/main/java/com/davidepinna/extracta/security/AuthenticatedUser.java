package com.davidepinna.extracta.security;

import com.davidepinna.extracta.model.UserRole;

public record AuthenticatedUser(Long userId, Long companyId, String email, UserRole role) {}
