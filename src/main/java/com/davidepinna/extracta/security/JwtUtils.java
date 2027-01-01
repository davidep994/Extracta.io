package com.davidepinna.extracta.security;

import com.auth0.jwt.JWT;
import com.auth0.jwt.algorithms.Algorithm;
import com.auth0.jwt.interfaces.DecodedJWT;
import com.davidepinna.extracta.model.UserAccount;
import com.davidepinna.extracta.model.UserRole;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.time.temporal.ChronoUnit;

@Component
public class JwtUtils {

    private static final String ISSUER = "ExtractaAPI";

    private final Algorithm algorithm;
    private final long expirationHours;

    public JwtUtils(
            @Value("${extracta.jwt.secret:}") String secret,
            @Value("${extracta.jwt.expiration-hours:24}") long expirationHours) {
        if (secret == null || secret.length() < 32) {
            throw new IllegalStateException("JWT_SECRET must be configured with at least 32 characters");
        }
        this.algorithm = Algorithm.HMAC256(secret);
        this.expirationHours = expirationHours;
    }

    public String generateToken(UserAccount user) {
        Instant now = Instant.now();
        return JWT.create()
                .withSubject(user.getEmail())
                .withIssuer(ISSUER)
                .withClaim("userId", user.getId())
                .withClaim("companyId", user.getCompany().getId())
                .withClaim("role", user.getRole().name())
                .withIssuedAt(now)
                .withExpiresAt(now.plus(expirationHours, ChronoUnit.HOURS))
                .sign(algorithm);
    }

    public AuthenticatedUser validateToken(String token) {
        try {
            DecodedJWT jwt = JWT.require(algorithm)
                    .withIssuer(ISSUER)
                    .build()
                    .verify(token);
            return new AuthenticatedUser(
                    jwt.getClaim("userId").asLong(),
                    jwt.getClaim("companyId").asLong(),
                    jwt.getSubject(),
                    UserRole.valueOf(jwt.getClaim("role").asString()));
        } catch (Exception e) {
            return null;
        }
    }
}
