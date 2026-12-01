package com.calitrack.auth.service;

import com.calitrack.entities.User;
import com.calitrack.auth.response.TokenResponse;
import com.calitrack.auth.UserRepository;
import com.calitrack.auth.LoginRequest;
import com.calitrack.auth.RegisterRequest;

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

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import com.calitrack.common.ApiException;

/** Only collaborators' interfaces are mocked: AuthService is tested without JWT, database or hashing details. */
class DefaultAuthServiceTest {

    private static final Instant NOW = Instant.parse("2026-12-01T12:00:00Z");
    private static final UUID USER_ID = UUID.randomUUID();

    private final UserRepository users = mock(UserRepository.class);
    private final AccessTokenIssuer accessTokens = mock(AccessTokenIssuer.class);
    private final RefreshTokenService refreshTokens = mock(RefreshTokenService.class);
    private final BCryptPasswordEncoder encoder = new BCryptPasswordEncoder(4); // cheap for tests

    private AuthService service;

    @BeforeEach
    void setUp() {
        service = new DefaultAuthService(users, encoder, accessTokens, refreshTokens,
                Clock.fixed(NOW, ZoneOffset.UTC));
        when(accessTokens.issue(any())).thenReturn(
                new AccessTokenIssuer.AccessToken("access-jwt", NOW.plus(Duration.ofMinutes(15)), 900));
        when(refreshTokens.issue(any())).thenReturn("raw-refresh-token");
    }

    private User storedUser(String password) {
        User user = mock(User.class);
        when(user.getId()).thenReturn(USER_ID);
        when(user.getPasswordHash()).thenReturn(encoder.encode(password));
        return user;
    }

    // ---- register ----

    @Test
    void registerNormalizesEmailHashesPasswordAndReturnsTokens() {
        User created = storedUser("irrelevant1");
        when(users.saveAndFlush(any(User.class))).thenReturn(created);

        TokenResponse response = service.register(new RegisterRequest("  Xavier@Test.com ", "Test1234!"));

        ArgumentCaptor<User> saved = ArgumentCaptor.forClass(User.class);
        verify(users).saveAndFlush(saved.capture());
        assertThat(saved.getValue().getEmail()).isEqualTo("xavier@test.com");
        assertThat(saved.getValue().getPasswordHash()).isNotEqualTo("Test1234!");
        assertThat(encoder.matches("Test1234!", saved.getValue().getPasswordHash())).isTrue();
        assertThat(response.accessToken()).isEqualTo("access-jwt");
        assertThat(response.refreshToken()).isEqualTo("raw-refresh-token");
        assertThat(response.expiresIn()).isEqualTo(900);
        verify(accessTokens).issue(USER_ID);
        verify(refreshTokens).issue(USER_ID);
    }

    @Test
    void registerRejectsExistingEmailWith409() {
        when(users.existsByEmail("a@b.com")).thenReturn(true);

        assertThatThrownBy(() -> service.register(new RegisterRequest("A@B.com", "Test1234!")))
                .isInstanceOfSatisfying(ApiException.class, e -> assertThat(e.getStatus()).isEqualTo(HttpStatus.CONFLICT));
        verify(users, never()).saveAndFlush(any());
    }

    @Test
    void registerTurnsRaceOnUniqueConstraintInto409() {
        when(users.saveAndFlush(any(User.class))).thenThrow(new DataIntegrityViolationException("duplicate"));

        assertThatThrownBy(() -> service.register(new RegisterRequest("a@b.com", "Test1234!")))
                .isInstanceOfSatisfying(ApiException.class, e -> assertThat(e.getStatus()).isEqualTo(HttpStatus.CONFLICT));
    }

    @Test
    void registerRejectsPasswordOver72Bytes() {
        String password = "é".repeat(40) + "1"; // 41 characters, 81 bytes

        assertThatThrownBy(() -> service.register(new RegisterRequest("a@b.com", password)))
                .isInstanceOfSatisfying(ApiException.class, e -> assertThat(e.getStatus()).isEqualTo(HttpStatus.BAD_REQUEST));
    }

    // ---- login ----

    @Test
    void loginWithCorrectPasswordReturnsTokens() {
        User existing = storedUser("Test1234!");
        when(users.findByEmail("xavier@test.com")).thenReturn(Optional.of(existing));

        TokenResponse response = service.login(new LoginRequest(" XAVIER@test.com ", "Test1234!"));

        assertThat(response.accessToken()).isEqualTo("access-jwt");
    }

    @Test
    void wrongPasswordAndUnknownEmailGiveTheSame401() {
        User known = storedUser("Test1234!");
        when(users.findByEmail("known@test.com")).thenReturn(Optional.of(known));
        when(users.findByEmail("unknown@test.com")).thenReturn(Optional.empty());

        ApiException wrongPassword = catchApi(() -> service.login(new LoginRequest("known@test.com", "Wrong1234")));
        ApiException unknownEmail = catchApi(() -> service.login(new LoginRequest("unknown@test.com", "Test1234!")));

        assertThat(wrongPassword.getStatus()).isEqualTo(HttpStatus.UNAUTHORIZED);
        assertThat(unknownEmail.getStatus()).isEqualTo(HttpStatus.UNAUTHORIZED);
        assertThat(wrongPassword.getMessage()).isEqualTo(unknownEmail.getMessage());
        verify(refreshTokens, never()).issue(any());
    }

    @Test
    void loginWithOverlongPasswordIs401NotAnError() {
        User existing = storedUser("Test1234!");
        when(users.findByEmail(anyString())).thenReturn(Optional.of(existing));

        ApiException e = catchApi(() -> service.login(new LoginRequest("a@b.com", "x".repeat(150))));

        assertThat(e.getStatus()).isEqualTo(HttpStatus.UNAUTHORIZED);
    }

    // ---- refresh / logout (delegation) ----

    @Test
    void refreshIssuesNewTokensForTheUserOfTheConsumedToken() {
        when(refreshTokens.consume("old")).thenReturn(USER_ID);

        TokenResponse response = service.refresh("old");

        assertThat(response.refreshToken()).isEqualTo("raw-refresh-token");
        verify(accessTokens).issue(USER_ID);
    }

    @Test
    void refreshWithRejectedTokenIssuesNothing() {
        when(refreshTokens.consume("bad")).thenThrow(ApiException.unauthorized("Invalid refresh token"));

        ApiException e = catchApi(() -> service.refresh("bad"));

        assertThat(e.getStatus()).isEqualTo(HttpStatus.UNAUTHORIZED);
        verify(accessTokens, never()).issue(any());
        verify(refreshTokens, never()).issue(any());
    }

    @Test
    void logoutRevokesThroughTheRefreshTokenService() {
        service.logout("t");

        verify(refreshTokens).revoke("t");
    }

    private static ApiException catchApi(Runnable action) {
        try {
            action.run();
        } catch (ApiException e) {
            return e;
        }
        throw new AssertionError("expected ApiException");
    }
}
