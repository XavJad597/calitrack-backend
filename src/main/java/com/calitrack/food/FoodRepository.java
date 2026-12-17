package com.calitrack.food;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;
import java.math.BigDecimal;
import com.calitrack.food.off.OffProduct;

/**
 * A user sees every shared food (OFF, SEED, COMMUNITY) and their own CUSTOM foods, never another
 * user's CUSTOM food. Search runs on our own table only (never on the OFF API).
 */
@Repository
public class FoodRepository {

    private static final String SUMMARY_COLUMNS = """
            f.id, f.source, f.name, f.brand, f.barcode, f.basis, f.kcal_per_100, f.protein_per_100,
            f.carbs_per_100, f.fat_per_100, f.verified, f.image_ref
            """;

    private final JdbcClient jdbc;

    public FoodRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    /**
     * Matches names containing the text or similar to it (typos). Order: names starting with the text,
     * then own foods, curated foods, OFF, community; then closest spelling, then shorter names.
     */
    public List<FoodSummary> search(UUID userId, String text, int limit) {
        String escaped = text.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
        return jdbc.sql("SELECT " + SUMMARY_COLUMNS + """
                       , p.id AS portion_id, p.label AS portion_label, p.amount AS portion_amount
                FROM foods f
                LEFT JOIN food_portions p ON p.food_id = f.id AND p.is_default
                WHERE (f.owner_id IS NULL OR f.owner_id = :userId)
                  AND (f.name ILIKE :contains OR f.name % :text)
                ORDER BY (f.name ILIKE :prefix) DESC,
                         CASE f.source WHEN 'CUSTOM' THEN 0 WHEN 'SEED' THEN 1 WHEN 'OFF' THEN 2 ELSE 3 END,
                         similarity(f.name, :text) DESC,
                         length(f.name),
                         f.name
                LIMIT :limit
                """)
                .param("userId", userId)
                .param("text", text)
                .param("contains", "%" + escaped + "%")
                .param("prefix", escaped + "%")
                .param("limit", limit)
                .query(FoodRepository::toSummary)
                .list();
    }

    public Optional<FoodDetail> findVisible(UUID userId, long foodId) {
        Optional<FoodSummary> food = jdbc.sql("SELECT " + SUMMARY_COLUMNS + """
                       , NULL::bigint AS portion_id, NULL::text AS portion_label, NULL::numeric AS portion_amount
                FROM foods f
                WHERE f.id = :id AND (f.owner_id IS NULL OR f.owner_id = :userId)
                """)
                .param("id", foodId)
                .param("userId", userId)
                .query(FoodRepository::toSummary)
                .optional();
        return food.map(f -> new FoodDetail(f.id(), f.source(), f.name(), f.brand(), f.barcode(), f.basis(),
                f.kcalPer100(), f.proteinPer100(), f.carbsPer100(), f.fatPer100(), f.verified(), f.imageRef(),
                findPortions(foodId)));
    }

    private List<PortionResponse> findPortions(long foodId) {
        return jdbc.sql("""
                SELECT id, label, amount, is_default FROM food_portions
                WHERE food_id = :foodId ORDER BY sort_order, id
                """)
                .param("foodId", foodId)
                .query((rs, n) -> new PortionResponse(rs.getLong("id"), rs.getString("label"),
                        rs.getBigDecimal("amount"), rs.getBoolean("is_default")))
                .list();
    }

    private static FoodSummary toSummary(ResultSet rs, int rowNum) throws SQLException {
        long portionId = rs.getLong("portion_id");
        PortionResponse defaultPortion = rs.wasNull() ? null
                : new PortionResponse(portionId, rs.getString("portion_label"), rs.getBigDecimal("portion_amount"),
                        true);
        return new FoodSummary(rs.getLong("id"), rs.getString("source"), rs.getString("name"),
                rs.getString("brand"), rs.getString("barcode"), rs.getString("basis"),
                rs.getBigDecimal("kcal_per_100"), rs.getBigDecimal("protein_per_100"),
                rs.getBigDecimal("carbs_per_100"), rs.getBigDecimal("fat_per_100"), rs.getBoolean("verified"),
                rs.getString("image_ref"), defaultPortion);
    }

    /** The user's most recently logged foods, each once, newest first. */
    public List<FoodSummary> findRecentlyLogged(UUID userId, int limit) {
        return jdbc.sql("SELECT " + SUMMARY_COLUMNS + """
                       , p.id AS portion_id, p.label AS portion_label, p.amount AS portion_amount
                FROM (SELECT food_id, max(created_at) AS last_logged
                      FROM diary_entries
                      WHERE user_id = :userId AND food_id IS NOT NULL
                      GROUP BY food_id
                      ORDER BY last_logged DESC
                      LIMIT :limit) recent
                JOIN foods f ON f.id = recent.food_id
                LEFT JOIN food_portions p ON p.food_id = f.id AND p.is_default
                WHERE f.owner_id IS NULL OR f.owner_id = :userId
                ORDER BY recent.last_logged DESC
                """)
                .param("userId", userId)
                .param("limit", limit)
                .query(FoodRepository::toSummary)
                .list();
    }

    /** Inserts a food and returns its id. CUSTOM foods belong to the user, COMMUNITY foods only remember the creator. */
    public long insertFood(UUID userId, String source, String name, String brand, String barcode, String basis,
            BigDecimal kcalPer100, BigDecimal proteinPer100, BigDecimal carbsPer100, BigDecimal fatPer100) {
        boolean custom = "CUSTOM".equals(source);
        return jdbc.sql("""
                INSERT INTO foods (source, name, brand, barcode, basis, kcal_per_100, protein_per_100,
                                   carbs_per_100, fat_per_100, owner_id, created_by, verified)
                VALUES (:source, :name, :brand, :barcode, :basis, :kcal, :protein, :carbs, :fat,
                        :ownerId, :createdBy, false)
                RETURNING id
                """)
                .param("source", source).param("name", name).param("brand", brand).param("barcode", barcode)
                .param("basis", basis).param("kcal", kcalPer100).param("protein", proteinPer100)
                .param("carbs", carbsPer100).param("fat", fatPer100)
                .param("ownerId", custom ? userId : null).param("createdBy", custom ? null : userId)
                .query(Long.class)
                .single();
    }

    /** The first portion is the default one. */
    public void insertPortions(long foodId, List<CreateFoodRequest.PortionRequest> portions) {
        for (int index = 0; index < portions.size(); index++) {
            jdbc.sql("""
                    INSERT INTO food_portions (food_id, label, amount, is_default, sort_order)
                    VALUES (:foodId, :label, :amount, :isDefault, :sortOrder)
                    """)
                    .param("foodId", foodId).param("label", portions.get(index).label())
                    .param("amount", portions.get(index).amount()).param("isDefault", index == 0)
                    .param("sortOrder", index)
                    .update();
        }
    }

    /** Id of the best visible food for any of the barcodes: curated first, then OFF, then community. */
    public Optional<Long> findIdByBarcode(UUID userId, List<String> barcodes) {
        return jdbc.sql("""
                SELECT f.id FROM foods f
                WHERE f.barcode IN (:barcodes) AND (f.owner_id IS NULL OR f.owner_id = :userId)
                ORDER BY CASE f.source WHEN 'SEED' THEN 0 WHEN 'OFF' THEN 1 ELSE 2 END, f.id
                LIMIT 1
                """)
                .param("barcodes", barcodes)
                .param("userId", userId)
                .query(Long.class)
                .optional();
    }

    /** Stores or refreshes an OFF food and returns its id; a serving becomes the default portion if there is none yet. */
    public long upsertOffFood(OffProduct product) {
        long foodId = jdbc.sql("""
                INSERT INTO foods (source, name, brand, barcode, basis, kcal_per_100, protein_per_100,
                                   carbs_per_100, fat_per_100, verified, synced_at)
                VALUES ('OFF', :name, :brand, :barcode, :basis, :kcal, :protein, :carbs, :fat, false, now())
                ON CONFLICT (barcode, source) DO UPDATE
                    SET name = EXCLUDED.name, brand = EXCLUDED.brand, basis = EXCLUDED.basis,
                        kcal_per_100 = EXCLUDED.kcal_per_100, protein_per_100 = EXCLUDED.protein_per_100,
                        carbs_per_100 = EXCLUDED.carbs_per_100, fat_per_100 = EXCLUDED.fat_per_100,
                        synced_at = now(), updated_at = now()
                RETURNING id
                """)
                .param("name", product.name()).param("brand", product.brand()).param("barcode", product.barcode())
                .param("basis", product.basis()).param("kcal", product.kcalPer100())
                .param("protein", product.proteinPer100()).param("carbs", product.carbsPer100())
                .param("fat", product.fatPer100())
                .query(Long.class)
                .single();
        if (product.servingAmount() != null) {
            jdbc.sql("""
                    INSERT INTO food_portions (food_id, label, amount, is_default, sort_order)
                    SELECT :foodId, :label, :amount, true, 0
                    WHERE NOT EXISTS (SELECT 1 FROM food_portions WHERE food_id = :foodId)
                    """)
                    .param("foodId", foodId).param("label", product.servingLabel())
                    .param("amount", product.servingAmount())
                    .update();
        }
        return foodId;
    }
}
