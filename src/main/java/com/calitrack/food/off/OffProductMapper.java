package com.calitrack.food.off;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/** Turns an OFF v2 product response into an {@link OffProduct}; values outside our column ranges become unknown. */
public final class OffProductMapper {

    static final String FIELDS = "code,product_name,brands,nutriments,serving_size,serving_quantity,"
            + "product_quantity_unit,categories_tags";

    private static final BigDecimal KJ_PER_KCAL = new BigDecimal("4.184");
    private static final BigDecimal MAX_KCAL = BigDecimal.valueOf(1000);
    private static final BigDecimal MAX_GRAMS = BigDecimal.valueOf(100);
    private static final BigDecimal MAX_SERVING = BigDecimal.valueOf(5000);
    private static final int MAX_LABEL_LENGTH = 60;

    private OffProductMapper() {
    }

    /** Empty when OFF does not know the product (status is not 1 or the product is missing). */
    @SuppressWarnings("unchecked")
    public static Optional<OffProduct> map(Map<String, Object> response, String requestedBarcode) {
        if (response == null || !Integer.valueOf(1).equals(asInteger(response.get("status")))
                || !(response.get("product") instanceof Map<?, ?> rawProduct)) {
            return Optional.empty();
        }
        Map<String, Object> product = (Map<String, Object>) rawProduct;
        Map<String, Object> nutriments = product.get("nutriments") instanceof Map<?, ?> found
                ? (Map<String, Object>) found
                : Map.of();

        BigDecimal serving = inRange(decimal(product.get("serving_quantity")), MAX_SERVING, false);
        return Optional.of(new OffProduct(
                requestedBarcode,
                text(product.get("product_name")),
                firstBrand(text(product.get("brands"))),
                basisOf(product),
                inRange(kcalOf(nutriments), MAX_KCAL, true),
                inRange(decimal(nutriments.get("proteins_100g")), MAX_GRAMS, true),
                inRange(decimal(nutriments.get("carbohydrates_100g")), MAX_GRAMS, true),
                inRange(decimal(nutriments.get("fat_100g")), MAX_GRAMS, true),
                serving,
                serving == null ? null : servingLabel(text(product.get("serving_size")))));
    }

    private static BigDecimal kcalOf(Map<String, Object> nutriments) {
        BigDecimal kcal = decimal(nutriments.get("energy-kcal_100g"));
        if (kcal != null) {
            return kcal;
        }
        BigDecimal kilojoules = decimal(nutriments.get("energy-kj_100g"));
        if (kilojoules == null) {
            kilojoules = decimal(nutriments.get("energy_100g"));
        }
        return kilojoules == null ? null : kilojoules.divide(KJ_PER_KCAL, 2, RoundingMode.HALF_UP);
    }

    private static String basisOf(Map<String, Object> product) {
        boolean liquidUnit = "ml".equalsIgnoreCase(text(product.get("product_quantity_unit")));
        boolean beverage = product.get("categories_tags") instanceof List<?> tags && tags.contains("en:beverages");
        return liquidUnit || beverage ? "ML" : "G";
    }

    private static String servingLabel(String servingSize) {
        String label = servingSize == null ? "1 serving" : "1 serving (" + servingSize + ")";
        return label.length() > MAX_LABEL_LENGTH ? "1 serving" : label;
    }

    private static String firstBrand(String brands) {
        if (brands == null) {
            return null;
        }
        String first = brands.split(",")[0].trim();
        return first.isEmpty() ? null : first;
    }

    private static BigDecimal inRange(BigDecimal value, BigDecimal max, boolean zeroAllowed) {
        if (value == null || value.signum() < 0 || value.compareTo(max) > 0 || (!zeroAllowed && value.signum() == 0)) {
            return null;
        }
        return value.setScale(2, RoundingMode.HALF_UP);
    }

    private static String text(Object value) {
        if (!(value instanceof String string) || string.isBlank()) {
            return null;
        }
        return string.trim();
    }

    /** OFF sends numbers as JSON numbers, but sometimes as strings. */
    private static BigDecimal decimal(Object value) {
        if (value instanceof Number number) {
            return new BigDecimal(number.toString());
        }
        if (value instanceof String string && !string.isBlank()) {
            try {
                return new BigDecimal(string.trim().replace(',', '.'));
            } catch (NumberFormatException notANumber) {
                return null;
            }
        }
        return null;
    }

    private static Integer asInteger(Object value) {
        return value instanceof Number number ? number.intValue() : null;
    }
}
