package com.calitrack.diary;

import java.math.BigDecimal;

/** Sum of the entries of one day. Entries with unknown macros add nothing to that macro. */
public record DiaryTotals(BigDecimal kcal, BigDecimal proteinG, BigDecimal carbsG, BigDecimal fatG) {
}
