package com.calitrack.goal;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

/** Body of PUT /api/me/goal. The sex-dependent calorie floor is checked in the service. */
public record GoalRequest(
        @NotNull(message = "Target is required")
        @Min(value = 500, message = "Target must be between 500 and 8000 kcal")
        @Max(value = 8000, message = "Target must be between 500 and 8000 kcal")
        Integer targetKcal) {
}
