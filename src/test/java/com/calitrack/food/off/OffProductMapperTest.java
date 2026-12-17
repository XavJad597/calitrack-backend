package com.calitrack.food.off;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.junit.jupiter.api.Test;

class OffProductMapperTest {

    private static Map<String, Object> response(Map<String, Object> product) {
        return Map.of("status", 1, "status_verbose", "product found", "product", product);
    }

    private static Map<String, Object> nutella() {
        Map<String, Object> product = new HashMap<>();
        product.put("code", "3017620422003");
        product.put("product_name", "Nutella");
        product.put("brands", "Ferrero, Nutella");
        product.put("product_quantity_unit", "g");
        product.put("nutriments", new HashMap<>(Map.of(
                "energy-kcal_100g", 539, "energy-kj_100g", 2252, "proteins_100g", 6.3,
                "carbohydrates_100g", 57.5, "fat_100g", 30.9)));
        return product;
    }

    @Test
    void mapsARealOffProduct() {
        OffProduct product = OffProductMapper.map(response(nutella()), "3017620422003").orElseThrow();

        assertThat(product.barcode()).isEqualTo("3017620422003");
        assertThat(product.name()).isEqualTo("Nutella");
        assertThat(product.brand()).isEqualTo("Ferrero");
        assertThat(product.basis()).isEqualTo("G");
        assertThat(product.kcalPer100()).isEqualByComparingTo("539");
        assertThat(product.proteinPer100()).isEqualByComparingTo("6.3");
        assertThat(product.carbsPer100()).isEqualByComparingTo("57.5");
        assertThat(product.fatPer100()).isEqualByComparingTo("30.9");
        assertThat(product.servingAmount()).isNull();
        assertThat(product.isComplete()).isTrue();
    }

    @Test
    void unknownProductIsEmpty() {
        Map<String, Object> notFound = Map.of("code", "00000017", "status", 0, "status_verbose", "no code or invalid code");

        assertThat(OffProductMapper.map(notFound, "00000017")).isEmpty();
        assertThat(OffProductMapper.map(null, "00000017")).isEmpty();
    }

    @Test
    void convertsKilojoulesWhenKcalIsMissing() {
        Map<String, Object> product = nutella();
        product.put("nutriments", Map.of("energy-kj_100g", 2092));

        assertThat(OffProductMapper.map(response(product), "1").orElseThrow().kcalPer100())
                .isEqualByComparingTo("500");
    }

    @Test
    void productWithoutCaloriesIsIncomplete() {
        Map<String, Object> product = nutella();
        product.put("nutriments", Map.of("proteins_100g", 6.3));

        OffProduct mapped = OffProductMapper.map(response(product), "1").orElseThrow();

        assertThat(mapped.kcalPer100()).isNull();
        assertThat(mapped.isComplete()).isFalse();
    }

    @Test
    void productWithoutNameIsIncomplete() {
        Map<String, Object> product = nutella();
        product.put("product_name", "  ");

        assertThat(OffProductMapper.map(response(product), "1").orElseThrow().isComplete()).isFalse();
    }

    @Test
    void valuesOutsideOurRangesBecomeUnknown() {
        Map<String, Object> product = nutella();
        product.put("nutriments", Map.of("energy-kcal_100g", 5000, "proteins_100g", 130, "fat_100g", -1,
                "carbohydrates_100g", 20));

        OffProduct mapped = OffProductMapper.map(response(product), "1").orElseThrow();

        assertThat(mapped.kcalPer100()).isNull();
        assertThat(mapped.proteinPer100()).isNull();
        assertThat(mapped.fatPer100()).isNull();
        assertThat(mapped.carbsPer100()).isEqualByComparingTo("20");
    }

    @Test
    void readsNumbersSentAsStrings() {
        Map<String, Object> product = nutella();
        product.put("nutriments", Map.of("energy-kcal_100g", "52,5", "proteins_100g", "abc"));

        OffProduct mapped = OffProductMapper.map(response(product), "1").orElseThrow();

        assertThat(mapped.kcalPer100()).isEqualByComparingTo("52.5");
        assertThat(mapped.proteinPer100()).isNull();
    }

    @Test
    void drinksAreMeasuredPerHundredMillilitres() {
        Map<String, Object> byUnit = nutella();
        byUnit.put("product_quantity_unit", "ml");
        Map<String, Object> byCategory = nutella();
        byCategory.put("categories_tags", List.of("en:beverages", "en:sodas"));

        assertThat(OffProductMapper.map(response(byUnit), "1").orElseThrow().basis()).isEqualTo("ML");
        assertThat(OffProductMapper.map(response(byCategory), "1").orElseThrow().basis()).isEqualTo("ML");
    }

    @Test
    void aServingBecomesTheDefaultPortion() {
        Map<String, Object> product = nutella();
        product.put("serving_size", "15 g");
        product.put("serving_quantity", 15);

        OffProduct mapped = OffProductMapper.map(response(product), "1").orElseThrow();

        assertThat(mapped.servingAmount()).isEqualByComparingTo(new BigDecimal("15"));
        assertThat(mapped.servingLabel()).isEqualTo("1 serving (15 g)");
    }

    @Test
    void aZeroOrHugeServingIsIgnored() {
        Map<String, Object> zero = nutella();
        zero.put("serving_quantity", 0);
        Map<String, Object> huge = nutella();
        huge.put("serving_quantity", 90000);

        assertThat(OffProductMapper.map(response(zero), "1").orElseThrow().servingAmount()).isNull();
        assertThat(OffProductMapper.map(response(huge), "1").orElseThrow().servingAmount()).isNull();
    }

    @Test
    void productWithoutNutrimentsMapsAsIncomplete() {
        Map<String, Object> product = new HashMap<>();
        product.put("product_name", "Mystery");

        Optional<OffProduct> mapped = OffProductMapper.map(response(product), "1");

        assertThat(mapped).isPresent();
        assertThat(mapped.get().isComplete()).isFalse();
    }
}
