package com.calitrack.common;

import java.time.Duration;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

/**
 * Application settings from the {@code app.*} section of application.yml.
 * Secrets come from environment variables (see application.yml / .env.example).
 */
@ConfigurationProperties(prefix = "app")
public record AppProperties(
        /** HMAC secret used to sign access tokens (JWT_SECRET). At least 32 bytes. */
        String jwtSecret,
        /** Lifetime of an access token. Short, because it cannot be revoked. */
        @DefaultValue("PT15M") Duration accessTokenTtl,
        /** Lifetime of a refresh token. Can be revoked, because it is stored in the database. */
        @DefaultValue("P30D") Duration refreshTokenTtl,
        /** User-Agent for Open Food Facts requests: AppName/Version (ContactEmail). */
        String offUserAgent,
        /** From address of emails (password reset codes). */
        @DefaultValue("no-reply@calitrack.local") String mailFrom) {
}
