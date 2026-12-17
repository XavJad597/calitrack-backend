package com.calitrack.food.off;

import java.util.Optional;

public interface OffProductImporter {

    /**
     * Fetches the barcode from Open Food Facts and stores it as an OFF food. Returns its id, or empty if
     * OFF does not know it, lacks the calories, or we already asked recently. 503 if OFF cannot answer now.
     */
    Optional<Long> importByBarcode(String barcode);
}
