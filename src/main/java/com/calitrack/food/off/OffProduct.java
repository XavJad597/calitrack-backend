package com.calitrack.food.off;

import java.math.BigDecimal;

/** A product as Open Food Facts describes it, already converted to our units (per 100 g or 100 ml). */
public record OffProduct(
        String barcode,
        String name,
        String brand,
        String basis,
        BigDecimal kcalPer100,
        BigDecimal proteinPer100,
        BigDecimal carbsPer100,
        BigDecimal fatPer100,
        BigDecimal servingAmount,
        String servingLabel) {

    /** Only products with a name and calories are stored as OFF foods. */
    public boolean isComplete() {
        return name != null && kcalPer100 != null;
    }
}
