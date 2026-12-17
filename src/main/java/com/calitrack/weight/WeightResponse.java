package com.calitrack.weight;

import java.math.BigDecimal;
import java.time.LocalDate;

/** One weigh-in, as returned by GET and POST /api/me/weights. */
public record WeightResponse(
        long id,
        LocalDate measuredOn,
        BigDecimal weightKg,
        String note) {
}
