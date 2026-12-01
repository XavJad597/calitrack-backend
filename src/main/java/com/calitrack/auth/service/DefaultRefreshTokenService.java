package com.calitrack.auth.service;

import com.calitrack.entities.RefreshToken;
import com.calitrack.auth.RefreshTokenRepository;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Clock;
import java.time.Instant;
import java.util.Base64;
import java.util.HexFormat;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.calitrack.common.ApiException;
import com.calitrack.common.AppProperties;

/** Opaque random tokens; only their SHA-256 hash is stored. Every token works once (rotation). */
@Service
public class DefaultRefreshTokenService implements RefreshTokenService {

    static final String INVALID_REFRESH_TOKEN = "Invalid refresh token";

    private static final SecureRandom RANDOM = new SecureRandom();
    private static final int TOKEN_BYTES = 32;

    private final RefreshTokenRepository repository;
    private final AppProperties props;
    private final Clock clock;

    public DefaultRefreshTokenService(RefreshTokenRepository repository, AppProperties props, Clock clock) {
        this.repository = repository;
        this.props = props;
        this.clock = clock;
    }

    @Override
    @Transactional
    public String issue(UUID userId) {
        Instant now = clock.instant();
        String raw = newRawValue();
        repository.save(new RefreshToken(userId, hash(raw), now.plus(props.refreshTokenTtl()), now));
        return raw;
    }

    /** noRollbackFor: revoking all sessions on reuse must be saved although we then throw. */
    @Override
    @Transactional(noRollbackFor = ApiException.class)
    public UUID consume(String presentedToken) {
        Instant now = clock.instant();
        RefreshToken stored = repository.findByTokenHash(hash(presentedToken))
                .orElseThrow(() -> ApiException.unauthorized(INVALID_REFRESH_TOKEN));

        if (stored.getRevokedAt() != null) {
            // Used before: it was copied. End every session of this user.
            repository.revokeAllByUserId(stored.getUserId(), now);
            throw ApiException.unauthorized(INVALID_REFRESH_TOKEN);
        }
        if (!stored.getExpiresAt().isAfter(now)) {
            throw ApiException.unauthorized("Refresh token expired");
        }
        stored.revoke(now);
        return stored.getUserId();
    }

    @Override
    @Transactional
    public void revoke(String presentedToken) {
        Instant now = clock.instant();
        repository.findByTokenHash(hash(presentedToken)).ifPresent(token -> token.revoke(now));
    }

    /** 256 random bits, URL-safe. */
    private static String newRawValue() {
        byte[] bytes = new byte[TOKEN_BYTES];
        RANDOM.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    /** SHA-256 (hex). Enough for random 256-bit tokens; no salt or slow hash needed. */
    static String hash(String token) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(token.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 is not available", e);
        }
    }
}
