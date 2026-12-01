package com.calitrack.auth.response;

/**
 * Returned by register, login and refresh. The mobile app reads accessToken and refreshToken;
 * expiresIn (seconds until the access token expires) is extra information.
 */
public record TokenResponse(String accessToken, String refreshToken, long expiresIn) {
}
