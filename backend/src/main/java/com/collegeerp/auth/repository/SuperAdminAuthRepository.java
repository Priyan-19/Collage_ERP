package com.collegeerp.auth.repository;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

@Repository
public class SuperAdminAuthRepository {

    private final JdbcTemplate jdbcTemplate;

    public SuperAdminAuthRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public Optional<SuperAdminRecord> findByEmail(String email) {
        var rows = jdbcTemplate.query(
                "SELECT id, full_name, email, password_hash, is_active FROM find_super_admin_by_email(?)",
                (rs, rowNum) -> new SuperAdminRecord(
                        UUID.fromString(rs.getString("id")),
                        rs.getString("full_name"),
                        rs.getString("email"),
                        rs.getString("password_hash"),
                        rs.getBoolean("is_active")),
                email);
        return rows.stream().findFirst();
    }

    public void insertRefreshToken(UUID userId, String tokenHash, String deviceInfo, Instant expiresAt) {
        jdbcTemplate.queryForObject(
                "SELECT insert_super_admin_refresh_token(?, ?, ?, ?)",
                UUID.class,
                userId,
                tokenHash,
                deviceInfo,
                Timestamp.from(expiresAt));
    }

    public Optional<SuperAdminRefreshRecord> findRefreshToken(String tokenHash) {
        var rows = jdbcTemplate.query(
                "SELECT id, user_id, email, full_name, is_active, expires_at, revoked_at FROM find_super_admin_refresh_token(?)",
                (rs, rowNum) -> {
                    Timestamp revokedTs = rs.getTimestamp("revoked_at");
                    return new SuperAdminRefreshRecord(
                            UUID.fromString(rs.getString("id")),
                            UUID.fromString(rs.getString("user_id")),
                            rs.getString("email"),
                            rs.getString("full_name"),
                            rs.getBoolean("is_active"),
                            rs.getTimestamp("expires_at").toInstant(),
                            revokedTs != null ? revokedTs.toInstant() : null);
                },
                tokenHash);
        return rows.stream().findFirst();
    }

    public boolean revokeRefreshToken(String tokenHash) {
        Boolean revoked = jdbcTemplate.queryForObject(
                "SELECT revoke_super_admin_refresh_token(?)",
                Boolean.class,
                tokenHash);
        return Boolean.TRUE.equals(revoked);
    }

    public void revokeAllRefreshTokens(UUID userId) {
        jdbcTemplate.query(
                "SELECT revoke_all_super_admin_refresh_tokens(?)",
                rs -> {
                },
                userId);
    }

    public record SuperAdminRecord(
            UUID id,
            String fullName,
            String email,
            String passwordHash,
            boolean isActive) {
    }

    public record SuperAdminRefreshRecord(
            UUID id,
            UUID userId,
            String email,
            String fullName,
            boolean isActive,
            Instant expiresAt,
            Instant revokedAt) {
        public boolean isRevoked() {
            return revokedAt != null;
        }

        public boolean isExpired() {
            return Instant.now().isAfter(expiresAt);
        }
    }
}