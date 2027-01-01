package com.davidepinna.extracta.controller;

import com.davidepinna.extracta.dto.AuthResponse;
import com.davidepinna.extracta.dto.CreateMemberRequest;
import com.davidepinna.extracta.dto.LoginRequest;
import com.davidepinna.extracta.dto.RegisterRequest;
import com.davidepinna.extracta.dto.UserResponse;
import com.davidepinna.extracta.service.AuthService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/register")
    public ResponseEntity<AuthResponse> register(@Valid @RequestBody RegisterRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(authService.register(request));
    }

    @PostMapping("/login")
    public AuthResponse login(@Valid @RequestBody LoginRequest request) {
        return authService.login(request);
    }

    @GetMapping("/me")
    public UserResponse me() {
        return authService.me();
    }

    @GetMapping("/members")
    public List<UserResponse> members() {
        return authService.listMembers();
    }

    @PostMapping("/members")
    @PreAuthorize("hasRole('OWNER')")
    public ResponseEntity<UserResponse> createMember(@Valid @RequestBody CreateMemberRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(authService.createMember(request));
    }
}
