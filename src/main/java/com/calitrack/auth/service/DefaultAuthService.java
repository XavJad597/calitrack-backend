package com.calitrack.auth.service;

import com.calitrack.entities.User;
import com.calitrack.auth.response.TokenResponse;
import com.calitrack.auth.UserRepository;
import com.calitrack.auth.LoginRequest;
import com.calitrack.auth.RegisterRequest;

import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.util.Locale;
import java.util.Optional;
import java.util.UUID;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.calitrack.common.ApiException;

/**
 * Orchestrates accounts and sign-in. It only knows the abstractions it needs: a user store, a password
 * encoder, an access-token issuer and a refresh-token service. Each can be replaced or faked in tests.
 */
@Service
public class DefaultAuthService implements AuthService {

    /** BCrypt only uses the first 72 bytes of a password. */
    private static final int BCRYPT_MAX_BYTES = 72;

    static final String INVALID_CREDENTIALS = "Invalid email or password";

    private final UserRepository users;
    private final PasswordEncoder passwordEncoder;
    private final AccessTokenIssuer accessTokens;
    private final RefreshTokenService refreshTokens;
    private final Clock clock;

    /** Compared against when the email is unknown, so login takes equally long either way. */
    private final String dummyHash;

    public DefaultAuthService(UserRepository users, PasswordEncoder passwordEncoder, AccessTokenIssuer accessTokens,
            RefreshTokenService refreshTokens, Clock clock) {
        this.users = users;
        this.passwordEncoder = passwordEncoder;
        this.accessTokens = accessTokens;
        this.refreshTokens = refreshTokens;
        this.clock = clock;
        this.dummyHash = passwordEncoder.encode("calitrack-timing-equaliser-1");
    }

    @Override
    @Transactional
    public TokenResponse register(RegisterRequest request) {
        String email = normalize(request.email());
        if (tooLongForBcrypt(request.password())) {
            throw ApiException.badRequest("password", "Password must be 8 to 72 characters");
        }
        if (users.existsByEmail(email)) {
            throw ApiException.conflict("An account with this email already exists");
        }
        User user;
        try {
            user = users.saveAndFlush(new User(email, passwordEncoder.encode(request.password()), clock.instant()));
        } catch (DataIntegrityViolationException e) {
            // Two registrations with the same email at the same moment: the unique constraint wins.
            throw ApiException.conflict("An account with this email already exists");
        }
        return issueTokens(user.getId());
    }

    @Override
    @Transactional
    public TokenResponse login(LoginRequest request) {
        Optional<User> user = users.findByEmail(normalize(request.email()));
        String hash = user.map(User::getPasswordHash).orElse(dummyHash);
        boolean passwordMatches = !tooLongForBcrypt(request.password())
                && passwordEncoder.matches(request.password(), hash);
        if (user.isEmpty() || !passwordMatches) {
            // Same message for "unknown email" and "wrong password": do not reveal which accounts exist.
            throw ApiException.unauthorized(INVALID_CREDENTIALS);
        }
        return issueTokens(user.get().getId());
    }

    /** noRollbackFor: a reuse alarm inside consume() must still be committed. */
    @Override
    @Transactional(noRollbackFor = ApiException.class)
    public TokenResponse refresh(String refreshToken) {
        return issueTokens(refreshTokens.consume(refreshToken));
    }

    @Override
    @Transactional
    public void logout(String refreshToken) {
        refreshTokens.revoke(refreshToken);
    }

    private TokenResponse issueTokens(UUID userId) {
        AccessTokenIssuer.AccessToken access = accessTokens.issue(userId);
        String refresh = refreshTokens.issue(userId);
        return new TokenResponse(access.value(), refresh, access.expiresInSeconds());
    }

    private static String normalize(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }

    private static boolean tooLongForBcrypt(String password) {
        return password.getBytes(StandardCharsets.UTF_8).length > BCRYPT_MAX_BYTES;
    }
}
