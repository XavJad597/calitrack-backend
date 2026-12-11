package com.calitrack.diary;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.http.HttpStatus;

import com.calitrack.common.ApiException;
import com.calitrack.food.FoodDetail;
import com.calitrack.food.FoodRepository;
import com.calitrack.food.PortionResponse;

class DefaultDiaryServiceTest {

    private static final UUID USER_ID = UUID.randomUUID();
    private static final LocalDate DAY = LocalDate.of(2026, 12, 11);
    private static final PortionResponse ROTI = new PortionResponse(7, "1 roti", new BigDecimal("250"), true);
    private static final FoodDetail FOOD = new FoodDetail(3, "SEED", "Roti kip", null, null, "G",
            new BigDecimal("200"), new BigDecimal("10"), new BigDecimal("30"), new BigDecimal("5"), true, null,
            List.of(ROTI));

    private final DiaryRepository diary = mock(DiaryRepository.class);
    private final FoodRepository foods = mock(FoodRepository.class);
    private final DiaryService service = new DefaultDiaryService(diary, foods);

    private static DiaryEntryResponse entry(String kcal, String protein) {
        return new DiaryEntryResponse(1, DAY, "LUNCH", 3L, 7L, BigDecimal.ONE, new BigDecimal("250"), "Roti kip",
                "1 roti", new BigDecimal(kcal), protein == null ? null : new BigDecimal(protein), null, null);
    }

    private static CreateDiaryEntryRequest create(Long portionId, String quantity) {
        return new CreateDiaryEntryRequest(DAY, "LUNCH", 3L, portionId, new BigDecimal(quantity));
    }

    // ---- getDay ----

    @Test
    void dayTotalsSumTheEntriesAndSkipUnknownMacros() {
        when(diary.findByDate(USER_ID, DAY)).thenReturn(List.of(entry("500", "20"), entry("300", null)));

        DiaryDayResponse day = service.getDay(USER_ID, DAY);

        assertThat(day.totals().kcal()).isEqualByComparingTo("800");
        assertThat(day.totals().proteinG()).isEqualByComparingTo("20");
        assertThat(day.totals().carbsG()).isEqualByComparingTo("0");
    }

    @Test
    void emptyDayHasZeroTotals() {
        when(diary.findByDate(USER_ID, DAY)).thenReturn(List.of());

        DiaryDayResponse day = service.getDay(USER_ID, DAY);

        assertThat(day.entries()).isEmpty();
        assertThat(day.totals().kcal()).isEqualByComparingTo("0");
    }

    // ---- addEntry ----

    @Test
    void addEntryStoresTheNutritionCalculatedFromTheFood() {
        when(foods.findVisible(USER_ID, 3L)).thenReturn(Optional.of(FOOD));

        service.addEntry(USER_ID, create(7L, "2"));

        ArgumentCaptor<EntryNutrition> nutrition = ArgumentCaptor.forClass(EntryNutrition.class);
        verify(diary).insert(eq(USER_ID), eq(DAY), eq("LUNCH"), eq(3L), eq(7L), eq(new BigDecimal("2")),
                eq("Roti kip"), nutrition.capture());
        assertThat(nutrition.getValue().amount()).isEqualByComparingTo("500");
        assertThat(nutrition.getValue().kcal()).isEqualByComparingTo("1000");
        assertThat(nutrition.getValue().portionLabel()).isEqualTo("1 roti");
    }

    @Test
    void addEntryRejectsAFoodTheUserCannotSee() {
        when(foods.findVisible(USER_ID, 3L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.addEntry(USER_ID, create(null, "100")))
                .isInstanceOfSatisfying(ApiException.class, e -> assertThat(e.getStatus()).isEqualTo(HttpStatus.NOT_FOUND));
        verify(diary, never()).insert(any(), any(), any(), anyLong(), any(), any(), any(), any());
    }

    @Test
    void addEntryRejectsAPortionOfAnotherFood() {
        when(foods.findVisible(USER_ID, 3L)).thenReturn(Optional.of(FOOD));

        assertThatThrownBy(() -> service.addEntry(USER_ID, create(99L, "1")))
                .isInstanceOfSatisfying(ApiException.class, e -> {
                    assertThat(e.getStatus()).isEqualTo(HttpStatus.BAD_REQUEST);
                    assertThat(e.getFieldErrors()).containsKey("portionId");
                });
    }

    @Test
    void addEntryRejectsMoreThan20KgOrLitres() {
        when(foods.findVisible(USER_ID, 3L)).thenReturn(Optional.of(FOOD));

        assertThatThrownBy(() -> service.addEntry(USER_ID, create(7L, "9000")))
                .isInstanceOfSatisfying(ApiException.class, e -> assertThat(e.getFieldErrors()).containsKey("quantity"));
    }

    // ---- updateEntry ----

    @Test
    void updateEntryRecalculatesFromTheFood() {
        when(diary.findById(USER_ID, 1L)).thenReturn(Optional.of(entry("250", "10")));
        when(foods.findVisible(USER_ID, 3L)).thenReturn(Optional.of(FOOD));
        when(diary.update(eq(USER_ID), eq(1L), any(), any(), any(), any())).thenReturn(Optional.of(entry("750", "30")));

        DiaryEntryResponse updated = service.updateEntry(USER_ID, 1L,
                new UpdateDiaryEntryRequest("DINNER", 7L, new BigDecimal("1.5")));

        ArgumentCaptor<EntryNutrition> nutrition = ArgumentCaptor.forClass(EntryNutrition.class);
        verify(diary).update(eq(USER_ID), eq(1L), eq("DINNER"), eq(7L), eq(new BigDecimal("1.5")), nutrition.capture());
        assertThat(nutrition.getValue().kcal()).isEqualByComparingTo("750");
        assertThat(updated.kcal()).isEqualByComparingTo("750");
    }

    @Test
    void updateEntryOfAnotherUserIsNotFound() {
        when(diary.findById(USER_ID, 1L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.updateEntry(USER_ID, 1L,
                new UpdateDiaryEntryRequest("DINNER", null, BigDecimal.TEN)))
                .isInstanceOfSatisfying(ApiException.class, e -> assertThat(e.getStatus()).isEqualTo(HttpStatus.NOT_FOUND));
    }

    @Test
    void updateEntryWhoseFoodWasRemovedIsAConflict() {
        DiaryEntryResponse orphan = new DiaryEntryResponse(1, DAY, "LUNCH", null, null, BigDecimal.ONE,
                new BigDecimal("250"), "Roti kip", "1 roti", new BigDecimal("250"), null, null, null);
        when(diary.findById(USER_ID, 1L)).thenReturn(Optional.of(orphan));

        assertThatThrownBy(() -> service.updateEntry(USER_ID, 1L,
                new UpdateDiaryEntryRequest("DINNER", null, BigDecimal.TEN)))
                .isInstanceOfSatisfying(ApiException.class, e -> assertThat(e.getStatus()).isEqualTo(HttpStatus.CONFLICT));
    }

    // ---- deleteEntry ----

    @Test
    void deleteEntryThatDoesNotExistIsNotFound() {
        when(diary.delete(USER_ID, 1L)).thenReturn(false);

        assertThatThrownBy(() -> service.deleteEntry(USER_ID, 1L))
                .isInstanceOfSatisfying(ApiException.class, e -> assertThat(e.getStatus()).isEqualTo(HttpStatus.NOT_FOUND));
    }

    @Test
    void deleteEntryRemovesIt() {
        when(diary.delete(USER_ID, 1L)).thenReturn(true);

        service.deleteEntry(USER_ID, 1L);

        verify(diary).delete(USER_ID, 1L);
    }
}
