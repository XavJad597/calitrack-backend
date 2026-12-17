package com.calitrack.food.off;

import java.util.Optional;

public interface OpenFoodFactsClient {

    /**
     * Fetches one product by barcode. Empty if OFF does not know it.
     * Throws {@link OffUnavailableException} if OFF cannot answer or our request budget is used up.
     */
    Optional<OffProduct> fetchProduct(String barcode);
}
