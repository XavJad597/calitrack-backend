package com.calitrack.food.off;

import java.time.Duration;
import java.util.Optional;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import com.calitrack.common.ApiException;
import com.calitrack.food.FoodRepository;

@Service
public class DefaultOffProductImporter implements OffProductImporter {

    static final Duration MISS_MEMORY = Duration.ofDays(7);

    private final OpenFoodFactsClient client;
    private final BarcodeLookupRepository lookups;
    private final FoodRepository foods;

    public DefaultOffProductImporter(OpenFoodFactsClient client, BarcodeLookupRepository lookups,
            FoodRepository foods) {
        this.client = client;
        this.lookups = lookups;
        this.foods = foods;
    }

    // No transaction on purpose: it would hold a database connection while we wait for OFF.
    @Override
    public Optional<Long> importByBarcode(String barcode) {
        if (lookups.hasRecentMiss(barcode, MISS_MEMORY)) {
            return Optional.empty();
        }
        Optional<OffProduct> found = fetch(barcode);
        if (found.isEmpty()) {
            lookups.rememberMiss(barcode, BarcodeLookupRepository.NOT_FOUND);
            return Optional.empty();
        }
        OffProduct product = found.get();
        if (!product.isComplete()) {
            lookups.rememberMiss(barcode, BarcodeLookupRepository.INCOMPLETE);
            return Optional.empty();
        }
        return Optional.of(foods.upsertOffFood(product));
    }

    private Optional<OffProduct> fetch(String barcode) {
        try {
            return client.fetchProduct(barcode);
        } catch (OffUnavailableException unavailable) {
            throw new ApiException(HttpStatus.SERVICE_UNAVAILABLE, "Product lookup is busy. Try again in a moment.");
        }
    }
}
