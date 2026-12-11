package com.calitrack.diary;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.calitrack.food.FoodDetail;
import com.calitrack.food.PortionResponse;

class EntryNutritionTest {

    private static FoodDetail food(String basis, String kcal, String protein, String carbs, String fat) {
        return new FoodDetail(1, "SEED", "Roti", null, null, basis, new BigDecimal(kcal),
                protein == null ? null : new BigDecimal(protein), carbs == null ? null : new BigDecimal(carbs),
                fat == null ? null : new BigDecimal(fat), true, null, List.of());
    }

    @Test
    void portionUnitMultipliesQuantityByPortionAmount() {
        PortionResponse roti = new PortionResponse(5, "1 roti", new BigDecimal("250"), true);

        EntryNutrition result = EntryNutrition.of(food("G", "200", "10", "30", "5"), roti, new BigDecimal("1.5"));

        assertThat(result.amount()).isEqualByComparingTo("375");
        assertThat(result.portionLabel()).isEqualTo("1 roti");
        assertThat(result.kcal()).isEqualByComparingTo("750");
        assertThat(result.proteinG()).isEqualByComparingTo("37.5");
        assertThat(result.carbsG()).isEqualByComparingTo("112.5");
        assertThat(result.fatG()).isEqualByComparingTo("18.8");
    }

    @Test
    void plainGramsUseTheQuantityAsAmountAndLabelG() {
        EntryNutrition result = EntryNutrition.of(food("G", "130", "2.7", "28.2", "0.3"), null, new BigDecimal("200"));

        assertThat(result.amount()).isEqualByComparingTo("200");
        assertThat(result.portionLabel()).isEqualTo("g");
        assertThat(result.kcal()).isEqualByComparingTo("260");
    }

    @Test
    void liquidsUseMlAsPlainUnit() {
        EntryNutrition result = EntryNutrition.of(food("ML", "42", null, null, null), null, new BigDecimal("330"));

        assertThat(result.portionLabel()).isEqualTo("ml");
    }

    @Test
    void caloriesAreRoundedToWholeNumbers() {
        EntryNutrition result = EntryNutrition.of(food("G", "89", "1.1", "22.8", "0.3"), null, new BigDecimal("118"));

        assertThat(result.kcal()).isEqualByComparingTo("105");
        assertThat(result.kcal().scale()).isZero();
    }

    @Test
    void unknownMacrosStayUnknown() {
        EntryNutrition result = EntryNutrition.of(food("G", "100", null, "10", null), null, new BigDecimal("50"));

        assertThat(result.proteinG()).isNull();
        assertThat(result.carbsG()).isEqualByComparingTo("5");
        assertThat(result.fatG()).isNull();
    }
}
