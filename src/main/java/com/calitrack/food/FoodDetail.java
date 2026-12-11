package com.calitrack.food;

import java.math.BigDecimal;
import java.util.List;

public record FoodDetail(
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
        List<PortionResponse> portions) {
}
