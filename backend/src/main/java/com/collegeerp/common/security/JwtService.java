package com.collegeerp.common.security;

import com.collegeerp.auth.config.JwtProperties;
import com.collegeerp.auth.domain.UserRole;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import jakarta.annotation.PostConstruct;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Instant;
import java.util.Base64;
import java.util.Date;
import java.util.HexFormat;
import java.util.UUID;

@Service
public class JwtService {

    private static final SecureRandom SECURE_RANDOM = new SecureRandom();
    private final JwtProperties jwtProperties;
    private SecretKey signingKey;

    public JwtService(JwtProperties jwtProperties) {
        this.jwtProperties = jwtProperties;
    }

    @PostConstruct
    void init() {
        if (jwtProperties.secret() == null || jwtProperties.secret().getBytes(StandardCharsets.UTF_8).length < 32) {
            throw new IllegalStateException("app.jwt.secret must be at least 32 bytes for HS256");
        }
        this.signingKey = Keys.hmacShaKeyFor(jwtProperties.secret().getBytes(StandardCharsets.UTF_8));
    }

    public String generateAccessToken(UserPrincipal principal) {
        Instant now = Instant.now();
        Instant expiresAt = now.plusSeconds(jwtProperties.accessTokenTtlMinutes() * 60L);

        var builder = Jwts.builder()
                .issuer(jwtProperties.issuer())
                .subject(principal.userId().toString())
                .issuedAt(Date.from(now))
                .expiration(Date.from(expiresAt))
                .claim("role", principal.role().name())
                .claim("name", principal.fullName());

        if (principal.collegeId() != null) {
            builder.claim("college_id", principal.collegeId().toString());
        }

        return builder.signWith(signingKey).compact();
    }

    public UserPrincipal parseAndExtractPrincipal(String token) {
        Claims claims = Jwts.parser()
                .verifyWith(signingKey)
                .requireIssuer(jwtProperties.issuer())
                .build()
                .parseSignedClaims(token)
                .getPayload();

        UUID userId = UUID.fromString(claims.getSubject());
        String roleStr = claims.get("role", String.class);
        if (roleStr == null) {
            throw new JwtException("Missing role claim");
        }
        UserRole role = UserRole.valueOf(roleStr);
        String collegeClaim = claims.get("college_id", String.class);
        UUID collegeId = (collegeClaim != null && !collegeClaim.isBlank()) ? UUID.fromString(collegeClaim) : null;
        String fullName = claims.get("name", String.class);

        return new UserPrincipal(userId, collegeId, role, fullName != null ? fullName : "", userId.toString(), true);
    }

    public long accessTokenTtlSeconds() {
        return jwtProperties.accessTokenTtlMinutes() * 60L;
    }

    public Instant refreshTokenExpiresAt() {
        return Instant.now().plusSeconds(jwtProperties.refreshTokenTtlDays() * 86_400L);
    }

    public String generateOpaqueRefreshToken() {
        byte[] bytes = new byte[32];
        SECURE_RANDOM.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    public String sha256Hex(String rawValue) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(rawValue.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(hash);
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException("SHA-256 unavailable", ex);
        }
    }
}