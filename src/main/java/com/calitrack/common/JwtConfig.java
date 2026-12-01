package com.calitrack.common;

import java.nio.charset.StandardCharsets;
import java.time.Clock;

import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.Environment;
import org.springframework.core.env.Profiles;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtValidators;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;

import com.nimbusds.jose.jwk.source.ImmutableSecret;

/** Beans for password hashing and for signing / validating access tokens (JWT, HS256). */
@Configuration
@EnableConfigurationProperties(AppProperties.class)
public class JwtConfig {

    public static final String ISSUER = "calitrack";

    private static final int MIN_SECRET_BYTES = 32;
    private static final String LOCAL_SECRET_PREFIX = "change-me";

    @Bean
    Clock clock() {
        return Clock.systemUTC();
    }

    @Bean
    PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    JwtEncoder jwtEncoder(AppProperties props, Environment env) {
        return new NimbusJwtEncoder(new ImmutableSecret<>(signingKey(props, env)));
    }

    @Bean
    JwtDecoder jwtDecoder(AppProperties props, Environment env) {
        NimbusJwtDecoder decoder = NimbusJwtDecoder.withSecretKey(signingKey(props, env))
                .macAlgorithm(MacAlgorithm.HS256)
                .build();
        // Default checks (expiry, not-before) plus: we must be the issuer.
        decoder.setJwtValidator(JwtValidators.createDefaultWithIssuer(ISSUER));
        return decoder;
    }

    /** Fails at startup (not at the first login) when the secret is missing, short, or a local default in prod. */
    private static SecretKey signingKey(AppProperties props, Environment env) {
        String secret = props.jwtSecret();
        byte[] bytes = secret == null ? new byte[0] : secret.getBytes(StandardCharsets.UTF_8);
        if (bytes.length < MIN_SECRET_BYTES) {
            throw new IllegalStateException(
                    "app.jwt-secret must be at least " + MIN_SECRET_BYTES + " bytes long (set JWT_SECRET)");
        }
        if (env.acceptsProfiles(Profiles.of("prod")) && secret.startsWith(LOCAL_SECRET_PREFIX)) {
            throw new IllegalStateException("JWT_SECRET must be set to a real secret in the prod profile");
        }
        return new SecretKeySpec(bytes, "HmacSHA256");
    }
}
