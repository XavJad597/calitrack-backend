package com.calitrack.food;

import java.util.List;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.calitrack.common.ApiException;
import java.math.BigDecimal;
import java.util.Objects;
import java.util.stream.Stream;
import java.util.regex.Pattern;
import com.calitrack.food.off.OffProductImporter;
import org.springframework.dao.DuplicateKeyException;

@Service
public class DefaultFoodService implements FoodService {

    static final int MIN_SEARCH_LENGTH = 2;
    static final int MAX_LIMIT = 50;
    static final BigDecimal MAX_MACRO_GRAMS_PER_100 = BigDecimal.valueOf(100);
    private static final Pattern BARCODE_PATTERN = Pattern.compile("[0-9]{8,14}");

    private final FoodRepository foods;
    private final OffProductImporter offImporter;

    public DefaultFoodService(FoodRepository foods, OffProductImporter offImporter) {
        this.foods = foods;
        this.offImporter = offImporter;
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

    @Override
    @Transactional
    public FoodDetail create(UUID userId, CreateFoodRequest request) {
        List<CreateFoodRequest.PortionRequest> portions = request.portions() == null ? List.of() : request.portions();
        checkPlausible(request, portions);

        String source = request.share() ? "COMMUNITY" : "CUSTOM";
        long foodId;
        try {
            foodId = foods.insertFood(userId, source, request.name().trim(), blankToNull(request.brand()),
                    request.barcode(), request.basis(), request.kcalPer100(), request.proteinPer100(),
                    request.carbsPer100(), request.fatPer100());
        } catch (DuplicateKeyException duplicate) {
            throw ApiException.conflict("A product with this barcode is already in the database");
        }
        foods.insertPortions(foodId, portions.stream()
                .map(portion -> new CreateFoodRequest.PortionRequest(portion.label().trim(), portion.amount()))
                .toList());
        return foods.findVisible(userId, foodId).orElseThrow();
    }

    private static void checkPlausible(CreateFoodRequest request, List<CreateFoodRequest.PortionRequest> portions) {
        BigDecimal macroGrams = Stream.of(request.proteinPer100(), request.carbsPer100(), request.fatPer100())
                .filter(Objects::nonNull)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        if (macroGrams.compareTo(MAX_MACRO_GRAMS_PER_100) > 0) {
            throw ApiException.badRequest("proteinPer100", "Protein, carbs and fat add up to more than 100 g");
        }
        if (request.barcode() != null && !request.share()) {
            throw ApiException.badRequest("barcode", "A barcode can only be added to a shared food");
        }
        long distinctLabels = portions.stream().map(portion -> portion.label().trim().toLowerCase()).distinct().count();
        if (distinctLabels != portions.size()) {
            throw ApiException.badRequest("portions", "Each portion needs a different name");
        }
    }

    private static String blankToNull(String text) {
        return text == null || text.isBlank() ? null : text.trim();
    }

    // Not read-only transactional: a miss imports from Open Food Facts, which writes.
    @Override
    public FoodDetail findByBarcode(UUID userId, String barcode) {
        String code = barcode == null ? "" : barcode.trim();
        if (!BARCODE_PATTERN.matcher(code).matches()) {
            throw ApiException.badRequest("barcode", "A barcode has 8 to 14 digits");
        }
        long foodId = foods.findIdByBarcode(userId, equivalentBarcodes(code))
                .or(() -> offImporter.importByBarcode(code))
                .orElseThrow(() -> ApiException.notFound("No product with this barcode"));
        return foods.findVisible(userId, foodId).orElseThrow();
    }

    /** UPC-A and EAN-13 are the same code, the EAN form just has a leading zero. */
    static List<String> equivalentBarcodes(String code) {
        if (code.length() == 12) {
            return List.of(code, "0" + code);
        }
        if (code.length() == 13 && code.startsWith("0")) {
            return List.of(code, code.substring(1));
        }
        return List.of(code);
    }
}
