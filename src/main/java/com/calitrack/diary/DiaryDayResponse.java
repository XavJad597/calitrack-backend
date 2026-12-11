package com.calitrack.diary;

import java.time.LocalDate;
import java.util.List;

/** Body of GET /api/diary: entries in the order they were logged, plus the day totals. */
public record DiaryDayResponse(LocalDate date, List<DiaryEntryResponse> entries, DiaryTotals totals) {
}
