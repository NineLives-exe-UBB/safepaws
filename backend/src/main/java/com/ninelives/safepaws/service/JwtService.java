package com.ninelives.safepaws.service;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.Date;
import java.util.Optional;

/**
 * Creates and checks the login tokens: HS256, signed with JWT_SECRET, valid for 24 hours (ADR 014).
 */
@Service
public class JwtService {

    private static final Duration TOKEN_VALIDITY = Duration.ofHours(24);
    private static final int MIN_SECRET_BYTES = 32;

    /**
     * A new token and when it expires, in the server's local time.
     */
    public record GeneratedToken(String token, LocalDateTime expiresAt) {
    }

    private final SecretKey signingKey;

    public JwtService(@Value("${app.jwt.secret}") String secret) {
        // HS256 needs a key of at least 256 bits (32 bytes); a shorter secret is easy to guess
        if (secret == null || secret.getBytes(StandardCharsets.UTF_8).length < MIN_SECRET_BYTES) {
            throw new IllegalStateException("JWT_SECRET must be at least 32 characters");
        }
        this.signingKey = new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256");
    }

    public GeneratedToken generateToken(Long userId) {
        Instant issuedAt = Instant.now().truncatedTo(ChronoUnit.SECONDS);
        Instant expiresAtInstant = issuedAt.plus(TOKEN_VALIDITY);

        String token = Jwts.builder()
                .subject(String.valueOf(userId))
                .issuedAt(Date.from(issuedAt))
                .expiration(Date.from(expiresAtInstant))
                .signWith(signingKey, Jwts.SIG.HS256)
                .compact();

        // the server's local time, like every other time in the API
        LocalDateTime expiresAt = LocalDateTime.ofInstant(expiresAtInstant, ZoneId.systemDefault());
        return new GeneratedToken(token, expiresAt);
    }

    public Optional<Long> extractUserId(String token) {
        if (token == null || token.isBlank()) {
            return Optional.empty();
        }
        try {
            Claims claims = Jwts.parser()
                    .verifyWith(signingKey)
                    .build()
                    .parseSignedClaims(token)
                    .getPayload();
            return Optional.of(Long.parseLong(claims.getSubject()));
        } catch (JwtException | IllegalArgumentException e) {
            return Optional.empty();
        }
    }
}
