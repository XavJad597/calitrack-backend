package com.calitrack.profile;

import java.math.BigDecimal;
import java.time.LocalDate;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Past;
import jakarta.validation.constraints.Pattern;

/** Body of PUT /api/me/profile. Values are the ones the app sends (lower-case ids, YYYY-MM-DD). */
public record ProfileRequest(
        @NotNull(message = "Sex is required")
        @Pattern(regexp = "female|male", message = "Sex must be female or male")
        String sex,

        @NotNull(message = "Date of birth is required")
        @Past(message = "Date of birth must be in the past")
        LocalDate dateOfBirth,

        @NotNull(message = "Height is required")
        @DecimalMin(value = "100", message = "Height must be between 100 and 250 cm")
        @DecimalMax(value = "250", message = "Height must be between 100 and 250 cm")
        @Digits(integer = 3, fraction = 1, message = "Height can have one decimal")
        BigDecimal heightCm,

        @NotNull(message = "Weight is required")
        @DecimalMin(value = "20", message = "Weight must be between 20 and 500 kg")
        @DecimalMax(value = "500", message = "Weight must be between 20 and 500 kg")
        @Digits(integer = 3, fraction = 1, message = "Weight can have one decimal")
        BigDecimal weightKg,

        @NotNull(message = "Activity level is required")
        @Pattern(regexp = "sedentary|light|moderate|very|extra", message = "Unknown activity level")
        String activityLevel,

        @NotNull(message = "Objective is required")
        @Pattern(regexp = "lose|maintain|gain", message = "Unknown objective")
        String objective,

        @NotNull(message = "Target is required")
        @Min(value = 500, message = "Target must be between 500 and 8000 kcal")
        @Max(value = 8000, message = "Target must be between 500 and 8000 kcal")
        Integer targetKcal) {
}
