package com.calitrack.food;

import java.math.BigDecimal;
import java.util.List;

import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * Body of POST /api/foods. Nutrition is per 100 g or per 100 ml (basis); null macros mean unknown.
 * share = false makes a private CUSTOM food, share = true a COMMUNITY food everyone can find.
 * The first portion becomes the default one.
 */
public record CreateFoodRequest(
        @NotBlank(message = "Name is required")
        @Size(max = 120, message = "Name can be at most 120 characters")
        String name,

        @Size(max = 80, message = "Brand can be at most 80 characters")
        String brand,

        @NotNull(message = "Basis is required")
        @Pattern(regexp = "G|ML", message = "Basis must be G or ML")
        String basis,

        @NotNull(message = "Calories are required")
        @DecimalMin(value = "0", message = "Calories must be between 0 and 1000 per 100")
        @DecimalMax(value = "1000", message = "Calories must be between 0 and 1000 per 100")
        @Digits(integer = 4, fraction = 2, message = "Calories can have two decimals")
        BigDecimal kcalPer100,

        @DecimalMin(value = "0", message = "Protein must be between 0 and 100 g")
        @DecimalMax(value = "100", message = "Protein must be between 0 and 100 g")
        @Digits(integer = 3, fraction = 2, message = "Protein can have two decimals")
        BigDecimal proteinPer100,

        @DecimalMin(value = "0", message = "Carbohydrates must be between 0 and 100 g")
        @DecimalMax(value = "100", message = "Carbohydrates must be between 0 and 100 g")
        @Digits(integer = 3, fraction = 2, message = "Carbohydrates can have two decimals")
        BigDecimal carbsPer100,

        @DecimalMin(value = "0", message = "Fat must be between 0 and 100 g")
        @DecimalMax(value = "100", message = "Fat must be between 0 and 100 g")
        @Digits(integer = 3, fraction = 2, message = "Fat can have two decimals")
        BigDecimal fatPer100,

        boolean share,

        @Pattern(regexp = "[0-9]{8,14}", message = "A barcode has 8 to 14 digits")
        String barcode,

        @Valid
        @Size(max = 5, message = "At most 5 portions")
        List<PortionRequest> portions) {

    /** A local unit such as "1 roti" = 250 g (ml for liquids). */
    public record PortionRequest(
            @NotBlank(message = "Portion name is required")
            @Size(max = 40, message = "Portion name can be at most 40 characters")
            String label,

            @NotNull(message = "Portion amount is required")
            @DecimalMin(value = "0.01", message = "Portion amount must be greater than 0")
            @DecimalMax(value = "20000", message = "Portion amount is too large")
            @Digits(integer = 5, fraction = 2, message = "Portion amount can have two decimals")
            BigDecimal amount) {
    }
}
