package com.davidepinna.extracta.controller;

import com.davidepinna.extracta.security.JwtUtils;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Map;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final JwtUtils jwtUtils;
    private final String demoUsername;
    private final String demoPassword;

    public AuthController(
            JwtUtils jwtUtils,
            @Value("${extracta.demo.username:}") String demoUsername,
            @Value("${extracta.demo.password:}") String demoPassword) {
        this.jwtUtils = jwtUtils;
        this.demoUsername = demoUsername;
        this.demoPassword = demoPassword;
    }

    @PostMapping("/login")
    public ResponseEntity<Map<String, String>> login(@RequestBody Map<String, String> credentials) {
        String username = credentials.getOrDefault("username", "");
        String password = credentials.getOrDefault("password", "");

        if (isDemoLoginConfigured()
                && constantTimeEquals(username, demoUsername)
                && constantTimeEquals(password, demoPassword)) {
            return ResponseEntity.ok(Map.of("token", jwtUtils.generateToken(username)));
        }

        return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                .body(Map.of("error", "Invalid credentials"));
    }

    private boolean isDemoLoginConfigured() {
        return demoUsername != null && !demoUsername.isBlank()
                && demoPassword != null && !demoPassword.isBlank();
    }

    private boolean constantTimeEquals(String left, String right) {
        return MessageDigest.isEqual(
                left.getBytes(StandardCharsets.UTF_8),
                right.getBytes(StandardCharsets.UTF_8));
    }
}
