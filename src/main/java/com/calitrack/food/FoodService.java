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

    /**
     * Looks a scanned barcode up in our own database. A UPC-A code (12 digits) and its EAN-13 form
     * (leading zero) match each other. 400 if the code is not 8 to 14 digits, 404 if unknown.
     */
    FoodDetail findByBarcode(UUID userId, String barcode);
}
