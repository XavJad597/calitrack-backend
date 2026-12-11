package com.calitrack.goal;

import java.time.LocalDate;

/** Body of GET and PUT /api/me/goal. minKcal is the lowest target the user may set. */
public record GoalResponse(
        LocalDate effectiveFrom,
        int targetKcal,
        int suggestedKcal,
        int minKcal,
        int proteinG,
        int carbsG,
        int fatG) {
}
