package com.calitrack.diary;

import java.math.BigDecimal;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

/** Body of PUT /api/diary/entries/{id}: the day and the food stay, meal / portion / quantity can change. */
public record UpdateDiaryEntryRequest(
        @NotNull(message = "Meal is required")
        @Pattern(regexp = "BREAKFAST|LUNCH|DINNER|SNACK", message = "Unknown meal")
        String meal,

        Long portionId,

        @NotNull(message = "Quantity is required")
        @DecimalMin(value = "0.01", message = "Quantity must be greater than 0")
        @DecimalMax(value = "10000", message = "Quantity is too large")
        @Digits(integer = 5, fraction = 2, message = "Quantity can have two decimals")
        BigDecimal quantity) {
}
