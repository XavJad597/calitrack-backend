package com.calitrack.auth;

import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.Optional;
import java.util.UUID;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/** Table password_reset_codes (V2). Only hashes are stored. */
@Repository
public class PasswordResetCodeRepository {

    /** A code that was issued and not used yet (it may be expired or out of attempts). */
    public record ResetCode(long id, String codeHash, int attempts, Instant expiresAt, Instant createdAt) {
    }

    private final JdbcClient jdbc;

    public PasswordResetCodeRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    public Optional<ResetCode> findLatestOpen(UUID userId) {
        return jdbc.sql("""
                SELECT id, code_hash, attempts, expires_at, created_at FROM password_reset_codes
                WHERE user_id = :userId AND used_at IS NULL
                ORDER BY created_at DESC, id DESC LIMIT 1
                """)
                .param("userId", userId)
                .query((rs, n) -> new ResetCode(rs.getLong("id"), rs.getString("code_hash"), rs.getInt("attempts"),
                        rs.getObject("expires_at", OffsetDateTime.class).toInstant(),
                        rs.getObject("created_at", OffsetDateTime.class).toInstant()))
                .optional();
    }

    /** Ends all open codes of a user (a new request replaces the old code). */
    public void closeOpenCodes(UUID userId, Instant now) {
        jdbc.sql("UPDATE password_reset_codes SET used_at = :now WHERE user_id = :userId AND used_at IS NULL")
                .param("now", utc(now)).param("userId", userId).update();
    }

    public void insert(UUID userId, String codeHash, Instant expiresAt, Instant now) {
        jdbc.sql("""
                INSERT INTO password_reset_codes (user_id, code_hash, expires_at, created_at)
                VALUES (:userId, :hash, :expires, :now)
                """)
                .param("userId", userId).param("hash", codeHash).param("expires", utc(expiresAt))
                .param("now", utc(now)).update();
    }

    public void incrementAttempts(long id) {
        jdbc.sql("UPDATE password_reset_codes SET attempts = attempts + 1 WHERE id = :id")
                .param("id", id).update();
    }

    public void markUsed(long id, Instant now) {
        jdbc.sql("UPDATE password_reset_codes SET used_at = :now WHERE id = :id")
                .param("now", utc(now)).param("id", id).update();
    }

    private static OffsetDateTime utc(Instant instant) {
        return OffsetDateTime.ofInstant(instant, ZoneOffset.UTC);
    }
}
