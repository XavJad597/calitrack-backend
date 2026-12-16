package com.calitrack.food;

import java.util.List;
import java.util.UUID;

public interface FoodService {

    /** Fuzzy name search. 400 if the text is shorter than 2 characters; limit is clamped to 1..50. */
    List<FoodSummary> search(UUID userId, String text, int limit);

    /** A food with all its portions; 404 if it does not exist or is another user's custom food. */
    FoodDetail get(UUID userId, long foodId);

    /** The user's most recently logged foods, newest first; limit is clamped to 1..50. */
    List<FoodSummary> recent(UUID userId, int limit);

    /**
     * Saves a new food: private (CUSTOM) or, when shared, COMMUNITY and unverified.
     * 400 for implausible values, 409 if the barcode already exists.
     */
    FoodDetail create(UUID userId, CreateFoodRequest request);
}
