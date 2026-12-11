package com.calitrack.diary;

import java.math.BigDecimal;
import java.math.RoundingMode;

import com.calitrack.food.FoodDetail;
import com.calitrack.food.PortionResponse;

/**
 * The snapshot stored on a diary entry: amount, portion label and the nutrition for that amount.
 * Calories are whole numbers (as the app shows them), so day totals always match the entries.
 */
record EntryNutrition(BigDecimal amount, String portionLabel, BigDecimal kcal, BigDecimal proteinG,
        BigDecimal carbsG, BigDecimal fatG) {

    private static final BigDecimal HUNDRED = BigDecimal.valueOf(100);

    /** portion null = plain grams or ml, where quantity is the amount itself. */
    static EntryNutrition of(FoodDetail food, PortionResponse portion, BigDecimal quantity) {
        BigDecimal amount = portion == null ? quantity : quantity.multiply(portion.amount());
        String label = portion == null ? food.basis().toLowerCase() : portion.label();
        return new EntryNutrition(
                amount.setScale(2, RoundingMode.HALF_UP),
                label,
                scaled(food.kcalPer100(), amount, 0),
                scaled(food.proteinPer100(), amount, 1),
                scaled(food.carbsPer100(), amount, 1),
                scaled(food.fatPer100(), amount, 1));
    }

    private static BigDecimal scaled(BigDecimal per100, BigDecimal amount, int scale) {
        if (per100 == null) {
            return null;
        }
        return per100.multiply(amount).divide(HUNDRED, scale, RoundingMode.HALF_UP);
    }
}
