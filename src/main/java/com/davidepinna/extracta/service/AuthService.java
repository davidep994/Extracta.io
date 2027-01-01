package com.davidepinna.extracta.service;

import com.davidepinna.extracta.dto.AuthResponse;
import com.davidepinna.extracta.dto.LoginRequest;
import com.davidepinna.extracta.dto.RegisterRequest;
import com.davidepinna.extracta.exception.ConflictException;
import com.davidepinna.extracta.exception.UnauthorizedException;
import com.davidepinna.extracta.model.Company;
import com.davidepinna.extracta.model.UserAccount;
import com.davidepinna.extracta.model.UserRole;
import com.davidepinna.extracta.repository.CompanyRepository;
import com.davidepinna.extracta.repository.UserAccountRepository;
import com.davidepinna.extracta.security.JwtUtils;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.text.Normalizer;
import java.util.Locale;

@Service
public class AuthService {

    private final CompanyRepository companyRepository;
    private final UserAccountRepository userAccountRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtUtils jwtUtils;

    public AuthService(CompanyRepository companyRepository,
                       UserAccountRepository userAccountRepository,
                       PasswordEncoder passwordEncoder,
                       JwtUtils jwtUtils) {
        this.companyRepository = companyRepository;
        this.userAccountRepository = userAccountRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtUtils = jwtUtils;
    }

    @Transactional
    public AuthResponse register(RegisterRequest request) {
        String email = normalizeEmail(request.email());
        if (userAccountRepository.existsByEmailIgnoreCase(email)) {
            throw new ConflictException("Email already registered");
        }
        String slug = uniqueSlug(request.companyName());
        Company company = companyRepository.save(new Company(request.companyName().trim(), slug));
        UserAccount user = new UserAccount(
                company,
                email,
                passwordEncoder.encode(request.password()),
                request.displayName().trim(),
                UserRole.OWNER);
        userAccountRepository.save(user);
        return toResponse(user);
    }

    @Transactional(readOnly = true)
    public AuthResponse login(LoginRequest request) {
        UserAccount user = userAccountRepository.findByEmailIgnoreCase(normalizeEmail(request.email()))
                .orElseThrow(() -> new UnauthorizedException("Invalid email or password"));
        if (!user.isEnabled() || !passwordEncoder.matches(request.password(), user.getPasswordHash())) {
            throw new UnauthorizedException("Invalid email or password");
        }
        return toResponse(user);
    }

    private AuthResponse toResponse(UserAccount user) {
        return new AuthResponse(
                jwtUtils.generateToken(user),
                user.getId(),
                user.getCompany().getId(),
                user.getCompany().getName(),
                user.getDisplayName(),
                user.getEmail(),
                user.getRole());
    }

    private String normalizeEmail(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }

    private String uniqueSlug(String companyName) {
        String normalized = Normalizer.normalize(companyName, Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "")
                .toLowerCase(Locale.ROOT)
                .replaceAll("[^a-z0-9]+", "-")
                .replaceAll("(^-|-$)", "");
        if (normalized.isBlank()) {
            normalized = "company";
        }
        String slug = normalized;
        int suffix = 2;
        while (companyRepository.existsBySlugIgnoreCase(slug)) {
            slug = normalized + "-" + suffix++;
        }
        return slug;
    }
}
