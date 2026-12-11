package com.calitrack.diary;

import java.time.LocalDate;
import java.util.UUID;

public interface DiaryService {

    /** All entries of one day plus the day totals. */
    DiaryDayResponse getDay(UUID userId, LocalDate date);

    /** Logs a food. 404 if the food is not visible to the user or the portion is not one of its portions. */
    DiaryEntryResponse addEntry(UUID userId, CreateDiaryEntryRequest request);

    /**
     * Changes meal, portion and quantity and recalculates the nutrition from the food.
     * 404 if the entry is not the user's; 409 if its food no longer exists (it can only be deleted then).
     */
    DiaryEntryResponse updateEntry(UUID userId, long entryId, UpdateDiaryEntryRequest request);

    /** 404 if the entry is not the user's. */
    void deleteEntry(UUID userId, long entryId);
}
