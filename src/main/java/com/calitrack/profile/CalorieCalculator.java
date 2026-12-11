package com.calitrack.profile;

import java.math.BigDecimal;

/**
 * Calorie target (spec 2.2), the same rules as the app (onboarding/calorieTarget.ts):
 * Mifflin-St Jeor x activity factor, then lose -500 / maintain 0 / gain +300, never suggested below the
 * safe floor, rounded to 10. The macro split 25/45/30 % (protein/carbs/fat) is an assumption, not in the spec.
 */
public final class CalorieCalculator {

    private CalorieCalculator() {
    }

    public record Macros(int proteinG, int carbsG, int fatG) {
    }

    public static int suggestedKcal(String sex, int ageYears, BigDecimal heightCm, BigDecimal weightKg,
            String activityLevel, String objective) {
        boolean male = "male".equals(sex);
        double bmr = 10 * weightKg.doubleValue() + 6.25 * heightCm.doubleValue() - 5 * ageYears + (male ? 5 : -161);
        double raw = bmr * activityFactor(activityLevel) + objectiveDelta(objective);
        return (int) (Math.round(Math.max(raw, calorieFloor(sex)) / 10.0) * 10);
    }

    /** Lowest target we allow: 1,500 kcal for men, 1,200 for women. */
    public static int calorieFloor(String sex) {
        return "male".equals(sex) ? 1500 : 1200;
    }

    public static Macros macros(int kcal) {
        return new Macros(
                (int) Math.round(kcal * 0.25 / 4),
                (int) Math.round(kcal * 0.45 / 4),
                (int) Math.round(kcal * 0.30 / 9));
    }

    static double activityFactor(String level) {
        return switch (level) {
            case "sedentary" -> 1.2;
            case "light" -> 1.375;
            case "moderate" -> 1.55;
            case "very" -> 1.725;
            case "extra" -> 1.9;
            default -> throw new IllegalArgumentException("Unknown activity level: " + level);
        };
    }

    static int objectiveDelta(String objective) {
        return switch (objective) {
            case "lose" -> -500;
            case "maintain" -> 0;
            case "gain" -> 300;
            default -> throw new IllegalArgumentException("Unknown objective: " + objective);
        };
    }
}
