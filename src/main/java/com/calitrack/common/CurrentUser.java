package com.calitrack.common;

import java.util.UUID;

import org.springframework.security.oauth2.jwt.Jwt;

/**
 * The authenticated user. The id comes from the verified access token (subject claim) and
 * nowhere else: never accept a user id from the request body, path or query for private data.
 */
public final class CurrentUser {

    private CurrentUser() {
    }

    public static UUID id(Jwt jwt) {
        return UUID.fromString(jwt.getSubject());
    }
}
