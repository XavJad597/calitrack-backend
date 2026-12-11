package com.calitrack.goal;

import java.time.Clock;
import java.time.LocalDate;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.calitrack.common.ApiException;
import com.calitrack.profile.CalorieCalculator;

@Service
public class DefaultGoalService implements GoalService {

    private final GoalRepository goals;
    private final Clock clock;

    public DefaultGoalService(GoalRepository goals, Clock clock) {
        this.goals = goals;
        this.clock = clock;
    }

    @Override
    @Transactional(readOnly = true)
    public GoalResponse getCurrent(UUID userId) {
        return toResponse(currentGoal(userId));
    }

    @Override
    @Transactional
    public GoalResponse adjustTarget(UUID userId, int targetKcal) {
        GoalRepository.CurrentGoal current = currentGoal(userId);
        int floor = CalorieCalculator.calorieFloor(current.sex());
        if (targetKcal < floor) {
            throw ApiException.badRequest("targetKcal", "Target must be at least " + floor + " kcal");
        }
        goals.insertGoal(userId, LocalDate.now(clock), current.suggestedKcal(), targetKcal,
                CalorieCalculator.macros(targetKcal), current.weightKgUsed(), current.calcVersion());
        return toResponse(currentGoal(userId));
    }

    private GoalRepository.CurrentGoal currentGoal(UUID userId) {
        return goals.findCurrent(userId).orElseThrow(() -> ApiException.notFound("Profile not set up yet"));
    }

    private static GoalResponse toResponse(GoalRepository.CurrentGoal goal) {
        return new GoalResponse(goal.effectiveFrom(), goal.targetKcal(), goal.suggestedKcal(),
                CalorieCalculator.calorieFloor(goal.sex()), goal.proteinG(), goal.carbsG(), goal.fatG());
    }
}
