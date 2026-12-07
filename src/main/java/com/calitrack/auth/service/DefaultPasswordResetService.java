package com.calitrack.auth.service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.HexFormat;
import java.util.Locale;
import java.util.Optional;
import java.util.UUID;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.calitrack.auth.PasswordResetCodeRepository;
import com.calitrack.auth.PasswordResetCodeRepository.ResetCode;
import com.calitrack.auth.RefreshTokenRepository;
import com.calitrack.auth.UserRepository;
import com.calitrack.common.ApiException;
import com.calitrack.entities.User;

/**
 * A 6-digit code has only a million values, so safety comes from: short life (15 min), at most 5 wrong
 * tries per code, one open code per user, and a 30 s pause between requests. Codes are stored as hashes.
 */
@Service
public class DefaultPasswordResetService implements PasswordResetService {

    static final String CODE_INCORRECT = "That code is not correct. Try again.";
    static final String CODE_EXPIRED = "This code has expired. Request a new one to continue.";
    static final Duration CODE_TTL = Duration.ofMinutes(15);
    static final Duration MIN_PAUSE = Duration.ofSeconds(30);
    static final int MAX_ATTEMPTS = 5;
    private static final int BCRYPT_MAX_BYTES = 72;

    private final UserRepository users;
    private final PasswordResetCodeRepository codes;
    private final RefreshTokenRepository refreshTokens;
    private final PasswordEncoder passwordEncoder;
    private final ResetCodeMailer mailer;
    private final Clock clock;
    private final SecureRandom random = new SecureRandom();

    public DefaultPasswordResetService(UserRepository users, PasswordResetCodeRepository codes,
            RefreshTokenRepository refreshTokens, PasswordEncoder passwordEncoder, ResetCodeMailer mailer,
            Clock clock) {
        this.users = users;
        this.codes = codes;
        this.refreshTokens = refreshTokens;
        this.passwordEncoder = passwordEncoder;
        this.mailer = mailer;
        this.clock = clock;
    }

    @Override
    @Transactional
    public void requestCode(String email) {
        Optional<User> user = users.findByEmail(normalize(email));
        if (user.isEmpty()) {
            return;
        }
        UUID userId = user.get().getId();
        Instant now = clock.instant();
        Optional<ResetCode> latest = codes.findLatestOpen(userId);
        if (latest.isPresent() && latest.get().createdAt().plus(MIN_PAUSE).isAfter(now)) {
            return; // asked again within 30 s: keep the code that was just sent
        }
        String code = String.format("%06d", random.nextInt(1_000_000));
        codes.closeOpenCodes(userId, now);
        codes.insert(userId, hash(userId, code), now.plus(CODE_TTL), now);
        mailer.send(user.get().getEmail(), code, (int) CODE_TTL.toMinutes());
    }

    /** noRollbackFor: a wrong try must still be counted. */
    @Override
    @Transactional(noRollbackFor = ApiException.class)
    public void verifyCode(String email, String code) {
        checkCode(email, code);
    }

    @Override
    @Transactional(noRollbackFor = ApiException.class)
    public void resetPassword(String email, String code, String newPassword) {
        if (newPassword.getBytes(StandardCharsets.UTF_8).length > BCRYPT_MAX_BYTES) {
            throw ApiException.badRequest("newPassword", "Password must be 8 to 72 characters");
        }
        Checked checked = checkCode(email, code);
        Instant now = clock.instant();
        User user = users.findById(checked.userId())
                .orElseThrow(() -> ApiException.badRequest("code", CODE_INCORRECT));
        user.changePasswordHash(passwordEncoder.encode(newPassword), now);
        users.saveAndFlush(user); // flush: the bulk update below clears the persistence context
        codes.markUsed(checked.codeId(), now);
        refreshTokens.revokeAllByUserId(user.getId(), now); // a reset signs out every device
    }

    private record Checked(UUID userId, long codeId) {
    }

    private Checked checkCode(String email, String code) {
        Optional<User> user = users.findByEmail(normalize(email));
        if (user.isEmpty()) {
            throw ApiException.badRequest("code", CODE_INCORRECT); // same answer as a wrong code
        }
        UUID userId = user.get().getId();
        ResetCode open = codes.findLatestOpen(userId)
                .orElseThrow(() -> ApiException.badRequest("code", CODE_EXPIRED));
        if (!open.expiresAt().isAfter(clock.instant()) || open.attempts() >= MAX_ATTEMPTS) {
            throw ApiException.badRequest("code", CODE_EXPIRED);
        }
        if (!MessageDigest.isEqual(hash(userId, code).getBytes(StandardCharsets.UTF_8),
                open.codeHash().getBytes(StandardCharsets.UTF_8))) {
            codes.incrementAttempts(open.id());
            throw ApiException.badRequest("code", CODE_INCORRECT);
        }
        return new Checked(userId, open.id());
    }

    private static String hash(UUID userId, String code) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256")
                    .digest((userId + ":" + code).getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e); // SHA-256 is always available
        }
    }

    private static String normalize(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }
}
