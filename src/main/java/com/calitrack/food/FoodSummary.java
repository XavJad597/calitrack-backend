package com.calitrack.food;

import java.math.BigDecimal;

/** One search hit. Nutrition is per 100 g or per 100 ml (basis); null macros mean unknown. */
public record FoodSummary(
        long id,
        String source,
        String name,
        String brand,
        String barcode,
        String basis,
        BigDecimal kcalPer100,
        BigDecimal proteinPer100,
        BigDecimal carbsPer100,
        BigDecimal fatPer100,
        boolean verified,
        String imageRef,
        PortionResponse defaultPortion) {
}
