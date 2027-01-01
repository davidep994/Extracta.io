package com.davidepinna.extracta.security;

import com.auth0.jwt.JWT;
import com.auth0.jwt.algorithms.Algorithm;
import com.auth0.jwt.interfaces.DecodedJWT;
import org.springframework.stereotype.Component;

import java.util.Date;

@Component
public class JwtUtils {

    // En producción, esto debe ir en las variables de entorno o application.yml
    private static final String SECRET_KEY = "MiClaveSuperSecretaQueNadieDebeSaberParaExtractaIO";
    private static final String ISSUER = "ExtractaAPI";
    private static final long EXPIRATION_TIME = 86400000; // 24 horas en milisegundos

    // Generar Token
    public String generateToken(String username) {
        return JWT.create()
                .withSubject(username)
                .withIssuer(ISSUER)
                .withIssuedAt(new Date())
                .withExpiresAt(new Date(System.currentTimeMillis() + EXPIRATION_TIME))
                .sign(Algorithm.HMAC256(SECRET_KEY));
    }

    // Validar y decodificar Token
    public String validateTokenAndGetUsername(String token) {
        try {
            DecodedJWT jwt = JWT.require(Algorithm.HMAC256(SECRET_KEY))
                    .withIssuer(ISSUER)
                    .build()
                    .verify(token);
            return jwt.getSubject();
        } catch (Exception e) {
            return null; // Token inválido o expirado
        }
    }
}