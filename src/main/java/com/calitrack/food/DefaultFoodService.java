package com.calitrack.food;

import java.util.List;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.calitrack.common.ApiException;

@Service
public class DefaultFoodService implements FoodService {

    static final int MIN_SEARCH_LENGTH = 2;
    static final int MAX_LIMIT = 50;

    private final FoodRepository foods;

    public DefaultFoodService(FoodRepository foods) {
        this.foods = foods;
    }

    @Override
    @Transactional(readOnly = true)
    public List<FoodSummary> search(UUID userId, String text, int limit) {
        String trimmed = text == null ? "" : text.trim();
        if (trimmed.length() < MIN_SEARCH_LENGTH) {
            throw ApiException.badRequest("q", "Type at least " + MIN_SEARCH_LENGTH + " characters to search");
        }
        return foods.search(userId, trimmed, Math.max(1, Math.min(limit, MAX_LIMIT)));
    }

    @Override
    @Transactional(readOnly = true)
    public FoodDetail get(UUID userId, long foodId) {
        return foods.findVisible(userId, foodId).orElseThrow(() -> ApiException.notFound("Food not found"));
    }

    @Override
    @Transactional(readOnly = true)
    public List<FoodSummary> recent(UUID userId, int limit) {
        return foods.findRecentlyLogged(userId, Math.max(1, Math.min(limit, MAX_LIMIT)));
    }
}
