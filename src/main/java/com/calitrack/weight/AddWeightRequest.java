package com.calitrack.weight;

import java.math.BigDecimal;
import java.time.LocalDate;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** Body of POST /api/me/weights. The app sends the user's own day, like the diary does. */
public record AddWeightRequest(
        @NotNull(message = "Date is required")
        LocalDate measuredOn,

        @NotNull(message = "Weight is required")
        @DecimalMin(value = "20", message = "Weight must be between 20 and 500 kg")
        @DecimalMax(value = "500", message = "Weight must be between 20 and 500 kg")
        @Digits(integer = 3, fraction = 1, message = "Weight can have one decimal")
        BigDecimal weightKg,

        @Size(max = 500, message = "Note can be at most 500 characters")
        String note) {
}
