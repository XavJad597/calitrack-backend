package com.calitrack.auth.service;

import java.time.Instant;
import java.util.UUID;

/** Creates short-lived access tokens. How they are built (JWT, signing key) is the implementation's business. */
public interface AccessTokenIssuer {

    AccessToken issue(UUID userId);

    /** {@code expiresInSeconds} is measured from the moment of signing, so callers never need a second clock. */
    record AccessToken(String value, Instant expiresAt, long expiresInSeconds) {
    }
}
