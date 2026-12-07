package com.calitrack.auth.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.UUID;

import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;

import org.junit.jupiter.api.Test;
import org.springframework.security.oauth2.core.DelegatingOAuth2TokenValidator;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtException;
import org.springframework.security.oauth2.jwt.JwtTimestampValidator;
import org.springframework.security.oauth2.jwt.JwtValidators;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;

import com.calitrack.common.AppProperties;
import com.calitrack.common.JwtConfig;
import com.nimbusds.jose.jwk.source.ImmutableSecret;

class JwtAccessTokenIssuerTest {

    private static final Instant NOW = Instant.parse("2026-12-01T12:00:00Z");

    private final SecretKey key = new SecretKeySpec(
            "0123456789abcdef0123456789abcdef".getBytes(StandardCharsets.UTF_8), "HmacSHA256");
    private final AppProperties props = new AppProperties("unused", Duration.ofMinutes(15), Duration.ofDays(30), "test", "no-reply@test.local");
    private final AccessTokenIssuer issuer = new JwtAccessTokenIssuer(
            new NimbusJwtEncoder(new ImmutableSecret<>(key)), props, Clock.fixed(NOW, ZoneOffset.UTC));

    @Test
    void tokenCarriesUserIdIssuerAndExpiry() {
        UUID userId = UUID.randomUUID();

        AccessTokenIssuer.AccessToken token = issuer.issue(userId);

        assertThat(token.expiresAt()).isEqualTo(NOW.plus(Duration.ofMinutes(15)));
        assertThat(token.expiresInSeconds()).isEqualTo(900);
        Jwt jwt = decoderAt(NOW.plusSeconds(60)).decode(token.value());
        assertThat(jwt.getSubject()).isEqualTo(userId.toString());
        assertThat(jwt.getClaimAsString("iss")).isEqualTo(JwtConfig.ISSUER);
        assertThat(jwt.getId()).isNotBlank();
    }

    @Test
    void tokenIsRejectedAfterItExpires() {
        AccessTokenIssuer.AccessToken token = issuer.issue(UUID.randomUUID());

        assertThatThrownBy(() -> decoderAt(NOW.plus(Duration.ofMinutes(16))).decode(token.value()))
                .isInstanceOf(JwtException.class);
    }

    @Test
    void everyTokenHasItsOwnId() {
        UUID userId = UUID.randomUUID();

        assertThat(issuer.issue(userId).value()).isNotEqualTo(issuer.issue(userId).value());
    }

    /** A decoder that believes it is `at`, so expiry can be tested without sleeping. */
    private NimbusJwtDecoder decoderAt(Instant at) {
        NimbusJwtDecoder decoder = NimbusJwtDecoder.withSecretKey(key).macAlgorithm(MacAlgorithm.HS256).build();
        JwtTimestampValidator timestamp = new JwtTimestampValidator(Duration.ZERO);
        timestamp.setClock(Clock.fixed(at, ZoneOffset.UTC));
        decoder.setJwtValidator(new DelegatingOAuth2TokenValidator<>(
                timestamp, JwtValidators.createDefaultWithIssuer(JwtConfig.ISSUER)));
        return decoder;
    }
}
