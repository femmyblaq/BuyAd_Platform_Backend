package com.devinhy.Buyad_Platform.security;


import com.devinhy.Buyad_Platform.model.User;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.time.Instant;
import java.util.Date;

@Service
public class JwtService {

    private final SecretKey signingKey;
    private final long accessExpiration;
    private final long onboardingExpiration;

    public JwtService(
            @Value("${app.jwt.secret}") String secret,
            @Value("${app.jwt.access-expiration}") long accessExpiration,
            @Value("${app.jwt.onboarding-expiration}") long onboardingExpiration
    ) {
        byte[] keyBytes = Decoders.BASE64.decode(secret);

        if (keyBytes.length < 32) {
            throw new IllegalArgumentException(
                    "JWT secret must contain at least 32 bytes"
            );
        }

        this.signingKey = Keys.hmacShaKeyFor(keyBytes);
        this.accessExpiration = accessExpiration;
        this.onboardingExpiration = onboardingExpiration;
    }

    public String generateOnboardingToken(User user) {
        return generateToken(
                user,
                "ONBOARDING",
                onboardingExpiration
        );
    }

    public String generateAccessToken(User user) {
        return generateToken(
                user,
                "ACCESS",
                accessExpiration
        );
    }

    private String generateToken(
            User user,
            String tokenType,
            long expiration
    ) {
        Instant now = Instant.now();

        var builder = Jwts.builder()
                .subject(user.getEmail())
                .claim("userId", user.getId())
                .claim("tokenType", tokenType)
                .issuedAt(Date.from(now))
                .expiration(Date.from(now.plusMillis(expiration)));

        if (user.getRole() != null) {
            builder.claim("role", user.getRole().name());
        }

        return builder
                .signWith(signingKey)
                .compact();
    }

    public Claims extractAllClaims(String token) {
        return Jwts.parser()
                .verifyWith(signingKey)
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }

    public String extractEmail(String token) {
        return extractAllClaims(token).getSubject();
    }

    public String extractTokenType(String token) {
        return extractAllClaims(token)
                .get("tokenType", String.class);
    }

    public boolean isOnboardingToken(String token) {

        Claims claims = extractAllClaims(token);

        return "ONBOARDING".equals(
                claims.get("tokenType", String.class)
        );
    }

    public boolean isTokenValid(
            String token,
            User user,
            String expectedTokenType
    ) {

        Claims claims = extractAllClaims(token);

        return claims.getSubject().equals(user.getEmail())
                && expectedTokenType.equals(
                claims.get("tokenType", String.class)
        );
    }


    public long getAccessExpiration() {
        return accessExpiration;
    }

    public long getOnboardingExpiration() {
        return onboardingExpiration;
    }

}
