package com.calitrack.diary;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import java.util.function.Function;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.calitrack.common.ApiException;
import com.calitrack.food.FoodDetail;
import com.calitrack.food.FoodRepository;
import com.calitrack.food.PortionResponse;

@Service
public class DefaultDiaryService implements DiaryService {

    // Keeps amount and kcal inside their column sizes.
    static final BigDecimal MAX_AMOUNT = BigDecimal.valueOf(20000);

    private final DiaryRepository diary;
    private final FoodRepository foods;

    public DefaultDiaryService(DiaryRepository diary, FoodRepository foods) {
        this.diary = diary;
        this.foods = foods;
    }

    @Override
    @Transactional(readOnly = true)
    public DiaryDayResponse getDay(UUID userId, LocalDate date) {
        List<DiaryEntryResponse> entries = diary.findByDate(userId, date);
        return new DiaryDayResponse(date, entries, totalsOf(entries));
    }

    @Override
    @Transactional
    public DiaryEntryResponse addEntry(UUID userId, CreateDiaryEntryRequest request) {
        FoodDetail food = foods.findVisible(userId, request.foodId())
                .orElseThrow(() -> ApiException.notFound("Food not found"));
        EntryNutrition nutrition = nutritionFor(food, request.portionId(), request.quantity());
        return diary.insert(userId, request.date(), request.meal(), food.id(), request.portionId(),
                request.quantity(), food.name(), nutrition);
    }

    @Override
    @Transactional
    public DiaryEntryResponse updateEntry(UUID userId, long entryId, UpdateDiaryEntryRequest request) {
        DiaryEntryResponse entry = findEntry(userId, entryId);
        FoodDetail food = entry.foodId() == null ? null : foods.findVisible(userId, entry.foodId()).orElse(null);
        if (food == null) {
            throw ApiException.conflict("This food no longer exists, so the entry can only be deleted");
        }
        EntryNutrition nutrition = nutritionFor(food, request.portionId(), request.quantity());
        return diary.update(userId, entryId, request.meal(), request.portionId(), request.quantity(), nutrition)
                .orElseThrow(() -> ApiException.notFound("Diary entry not found"));
    }

    @Override
    @Transactional
    public void deleteEntry(UUID userId, long entryId) {
        if (!diary.delete(userId, entryId)) {
            throw ApiException.notFound("Diary entry not found");
        }
    }

    private DiaryEntryResponse findEntry(UUID userId, long entryId) {
        return diary.findById(userId, entryId).orElseThrow(() -> ApiException.notFound("Diary entry not found"));
    }

    private static EntryNutrition nutritionFor(FoodDetail food, Long portionId, BigDecimal quantity) {
        PortionResponse portion = portionId == null ? null : food.portions().stream()
                .filter(candidate -> candidate.id() == portionId)
                .findFirst()
                .orElseThrow(() -> ApiException.badRequest("portionId", "Unknown portion for this food"));
        EntryNutrition nutrition = EntryNutrition.of(food, portion, quantity);
        if (nutrition.amount().compareTo(MAX_AMOUNT) > 0) {
            throw ApiException.badRequest("quantity", "That is more than 20,000 g or ml");
        }
        return nutrition;
    }

    private static DiaryTotals totalsOf(List<DiaryEntryResponse> entries) {
        return new DiaryTotals(
                sum(entries, DiaryEntryResponse::kcal),
                sum(entries, DiaryEntryResponse::proteinG),
                sum(entries, DiaryEntryResponse::carbsG),
                sum(entries, DiaryEntryResponse::fatG));
    }

    private static BigDecimal sum(List<DiaryEntryResponse> entries, Function<DiaryEntryResponse, BigDecimal> value) {
        return entries.stream().map(value).filter(Objects::nonNull)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }
}
