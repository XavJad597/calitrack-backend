package com.calitrack.diary;

import java.math.BigDecimal;
import java.time.LocalDate;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

/**
 * Body of POST /api/diary/entries. Nutrition is never sent: the server calculates it from the food.
 * portionId null = plain grams (or ml), then quantity is the amount itself.
 */
public record CreateDiaryEntryRequest(
        @NotNull(message = "Date is required")
        LocalDate date,

        @NotNull(message = "Meal is required")
        @Pattern(regexp = "BREAKFAST|LUNCH|DINNER|SNACK", message = "Unknown meal")
        String meal,

        @NotNull(message = "Food is required")
        Long foodId,

        Long portionId,

        @NotNull(message = "Quantity is required")
        @DecimalMin(value = "0.01", message = "Quantity must be greater than 0")
        @DecimalMax(value = "10000", message = "Quantity is too large")
        @Digits(integer = 5, fraction = 2, message = "Quantity can have two decimals")
        BigDecimal quantity) {
}
