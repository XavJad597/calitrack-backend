package com.calitrack.profile;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;

import org.junit.jupiter.api.Test;

/** Expected values calculated by hand (see comments), not by running the code. */
class CalorieCalculatorTest {

    @Test
    void femaleModerateMaintain() {
        // BMR = 650 + 1031.25 - 150 - 161 = 1370.25; x 1.55 = 2123.9 -> 2120
        assertThat(CalorieCalculator.suggestedKcal("female", 30, bd("165"), bd("65"), "moderate", "maintain"))
                .isEqualTo(2120);
    }

    @Test
    void maleSedentaryLose() {
        // BMR = 800 + 1125 - 150 + 5 = 1780; x 1.2 = 2136; - 500 = 1636 -> 1640
        assertThat(CalorieCalculator.suggestedKcal("male", 30, bd("180"), bd("80"), "sedentary", "lose"))
                .isEqualTo(1640);
    }

    @Test
    void neverBelowFloor() {
        // BMR = 400 + 937.5 - 250 - 161 = 926.5; x 1.2 - 500 = 611.8 -> floor 1200
        assertThat(CalorieCalculator.suggestedKcal("female", 50, bd("150"), bd("40"), "sedentary", "lose"))
                .isEqualTo(1200);
    }

    @Test
    void macros() {
        // 2000 kcal: protein 500/4 = 125, carbs 900/4 = 225, fat 600/9 = 66.7 -> 67
        assertThat(CalorieCalculator.macros(2000)).isEqualTo(new CalorieCalculator.Macros(125, 225, 67));
    }

    private static BigDecimal bd(String v) {
        return new BigDecimal(v);
    }
}
