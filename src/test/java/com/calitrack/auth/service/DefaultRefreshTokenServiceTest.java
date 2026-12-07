package com.calitrack.auth.service;

import com.calitrack.entities.RefreshToken;
import com.calitrack.auth.RefreshTokenRepository;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.http.HttpStatus;

import com.calitrack.common.ApiException;
import com.calitrack.common.AppProperties;

class DefaultRefreshTokenServiceTest {

    private static final Instant NOW = Instant.parse("2026-12-01T12:00:00Z");
    private static final UUID USER_ID = UUID.randomUUID();

    private final RefreshTokenRepository repository = mock(RefreshTokenRepository.class);
    private final AppProperties props = new AppProperties("unused", Duration.ofMinutes(15), Duration.ofDays(30), "test", "no-reply@test.local");
    private final RefreshTokenService service = new DefaultRefreshTokenService(
            repository, props, Clock.fixed(NOW, ZoneOffset.UTC));

    private RefreshToken tokenFor(String raw, Instant expiresAt) {
        RefreshToken stored = new RefreshToken(USER_ID, DefaultRefreshTokenService.hash(raw), expiresAt, NOW.minusSeconds(60));
        when(repository.findByTokenHash(DefaultRefreshTokenService.hash(raw))).thenReturn(Optional.of(stored));
        return stored;
    }

    // ---- issue ----

    @Test
    void issueStoresOnlyTheHashAndReturnsTheRawValue() {
        String raw = service.issue(USER_ID);

        ArgumentCaptor<RefreshToken> saved = ArgumentCaptor.forClass(RefreshToken.class);
        verify(repository).save(saved.capture());
        assertThat(saved.getValue().getUserId()).isEqualTo(USER_ID);
        assertThat(saved.getValue().getTokenHash()).isEqualTo(DefaultRefreshTokenService.hash(raw)).isNotEqualTo(raw);
        assertThat(saved.getValue().getExpiresAt()).isEqualTo(NOW.plus(Duration.ofDays(30)));
    }

    @Test
    void issuedValuesAreUniqueUrlSafeAnd256Bits() {
        String a = service.issue(USER_ID);
        String b = service.issue(USER_ID);

        assertThat(a).isNotEqualTo(b).matches("[A-Za-z0-9_-]{43}");
    }

    @Test
    void hashIsSha256Hex() {
        assertThat(DefaultRefreshTokenService.hash("abc"))
                .isEqualTo("ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad");
    }

    // ---- consume ----

    @Test
    void consumeRevokesTheTokenAndReturnsItsUser() {
        RefreshToken stored = tokenFor("old", NOW.plus(Duration.ofDays(1)));

        UUID userId = service.consume("old");

        assertThat(userId).isEqualTo(USER_ID);
        assertThat(stored.getRevokedAt()).isEqualTo(NOW);
    }

    @Test
    void reusingARevokedTokenRevokesAllSessionsOfThatUser() {
        RefreshToken stored = tokenFor("old", NOW.plus(Duration.ofDays(1)));
        stored.revoke(NOW.minusSeconds(30));

        assertThatThrownBy(() -> service.consume("old"))
                .isInstanceOfSatisfying(ApiException.class, e -> assertThat(e.getStatus()).isEqualTo(HttpStatus.UNAUTHORIZED));
        verify(repository).revokeAllByUserId(USER_ID, NOW);
    }

    @Test
    void expiredTokenIsRejectedAndLeftAlone() {
        RefreshToken stored = tokenFor("old", NOW.minusSeconds(1));

        assertThatThrownBy(() -> service.consume("old"))
                .isInstanceOfSatisfying(ApiException.class, e -> assertThat(e.getStatus()).isEqualTo(HttpStatus.UNAUTHORIZED));
        assertThat(stored.getRevokedAt()).isNull();
    }

    @Test
    void unknownTokenIsRejectedWithoutSideEffects() {
        when(repository.findByTokenHash(anyString())).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.consume("nope"))
                .isInstanceOfSatisfying(ApiException.class, e -> assertThat(e.getStatus()).isEqualTo(HttpStatus.UNAUTHORIZED));
        verify(repository, never()).revokeAllByUserId(any(), any());
    }

    // ---- revoke ----

    @Test
    void revokeEndsTheSession() {
        RefreshToken stored = tokenFor("t", NOW.plus(Duration.ofDays(1)));

        service.revoke("t");

        assertThat(stored.getRevokedAt()).isEqualTo(NOW);
    }

    @Test
    void revokeOfUnknownTokenDoesNothing() {
        when(repository.findByTokenHash(anyString())).thenReturn(Optional.empty());

        service.revoke("unknown"); // must not throw
    }
}
