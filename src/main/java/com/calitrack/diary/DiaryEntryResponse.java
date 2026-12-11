package com.calitrack.diary;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * One logged food. Name, portion label and nutrition are the snapshot taken when it was logged;
 * foodId / portionId are null once the food or portion was removed. Null macros mean unknown.
 */
public record DiaryEntryResponse(
        long id,
        LocalDate date,
        String meal,
        Long foodId,
        Long portionId,
        BigDecimal quantity,
        BigDecimal amount,
        String foodName,
        String portionLabel,
        BigDecimal kcal,
        BigDecimal proteinG,
        BigDecimal carbsG,
        BigDecimal fatG) {
}
