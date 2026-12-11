package com.calitrack.profile;

import java.math.BigDecimal;
import java.time.LocalDate;

/** Body of GET /api/me/profile. Same ids as {@link ProfileRequest}; weightKg is the latest weigh-in. */
public record ProfileResponse(
        String displayName,
        String sex,
        LocalDate dateOfBirth,
        BigDecimal heightCm,
        BigDecimal weightKg,
        String activityLevel,
        String objective) {
}
