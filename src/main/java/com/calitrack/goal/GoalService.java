package com.calitrack.goal;

import java.util.UUID;

public interface GoalService {

    /** The active goal; 404 while onboarding is not finished. */
    GoalResponse getCurrent(UUID userId);

    /** Adds a new goal with the given target and recalculated macros. 400 below the calorie floor. */
    GoalResponse adjustTarget(UUID userId, int targetKcal);
}
