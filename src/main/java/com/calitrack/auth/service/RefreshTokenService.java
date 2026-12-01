package com.calitrack.auth.service;

import java.util.UUID;

/** Life cycle of refresh tokens (sessions): create, use once, end. */
public interface RefreshTokenService {

    /** Creates and stores a new refresh token. Returns the raw value, which is only ever shown to the client. */
    String issue(UUID userId);

    /**
     * Uses up a refresh token and returns the user it belonged to.
     * Throws a 401 {@code ApiException} if it is unknown, expired, or already used (a reused token also ends
     * all sessions of that user).
     */
    UUID consume(String presentedToken);

    /** Ends one session. Unknown or already ended tokens are ignored. */
    void revoke(String presentedToken);
}
