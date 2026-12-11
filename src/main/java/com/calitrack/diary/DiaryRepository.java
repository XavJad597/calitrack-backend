package com.calitrack.diary;

import java.math.BigDecimal;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/** Every query is scoped to the user id from the token, so one user can never touch another's entries. */
@Repository
public class DiaryRepository {

    private static final String COLUMNS = """
            id, entry_date, meal, food_id, portion_id, quantity, amount, food_name, portion_label,
            kcal, protein_g, carbs_g, fat_g
            """;
    private static final String RETURNING_ENTRY = "RETURNING " + COLUMNS;

    private final JdbcClient jdbc;

    public DiaryRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    public List<DiaryEntryResponse> findByDate(UUID userId, LocalDate date) {
        return jdbc.sql("SELECT " + COLUMNS + """
                FROM diary_entries
                WHERE user_id = :userId AND entry_date = :date
                ORDER BY created_at, id
                """)
                .param("userId", userId)
                .param("date", date)
                .query(DiaryRepository::toEntry)
                .list();
    }

    public Optional<DiaryEntryResponse> findById(UUID userId, long entryId) {
        return jdbc.sql("SELECT " + COLUMNS + " FROM diary_entries WHERE id = :id AND user_id = :userId")
                .param("id", entryId)
                .param("userId", userId)
                .query(DiaryRepository::toEntry)
                .optional();
    }

    public DiaryEntryResponse insert(UUID userId, LocalDate date, String meal, long foodId, Long portionId,
            BigDecimal quantity, String foodName, EntryNutrition nutrition) {
        return jdbc.sql("""
                INSERT INTO diary_entries (user_id, entry_date, meal, food_id, portion_id, quantity, amount,
                                           food_name, portion_label, kcal, protein_g, carbs_g, fat_g)
                VALUES (:userId, :date, :meal, :foodId, :portionId, :quantity, :amount,
                        :foodName, :portionLabel, :kcal, :protein, :carbs, :fat)
                """ + RETURNING_ENTRY)
                .param("userId", userId).param("date", date).param("meal", meal).param("foodId", foodId)
                .param("portionId", portionId).param("quantity", quantity).param("amount", nutrition.amount())
                .param("foodName", foodName).param("portionLabel", nutrition.portionLabel())
                .param("kcal", nutrition.kcal()).param("protein", nutrition.proteinG())
                .param("carbs", nutrition.carbsG()).param("fat", nutrition.fatG())
                .query(DiaryRepository::toEntry)
                .single();
    }

    public Optional<DiaryEntryResponse> update(UUID userId, long entryId, String meal, Long portionId,
            BigDecimal quantity, EntryNutrition nutrition) {
        return jdbc.sql("""
                UPDATE diary_entries
                SET meal = :meal, portion_id = :portionId, quantity = :quantity, amount = :amount,
                    portion_label = :portionLabel, kcal = :kcal, protein_g = :protein, carbs_g = :carbs,
                    fat_g = :fat, updated_at = now()
                WHERE id = :id AND user_id = :userId
                """ + RETURNING_ENTRY)
                .param("id", entryId).param("userId", userId).param("meal", meal).param("portionId", portionId)
                .param("quantity", quantity).param("amount", nutrition.amount())
                .param("portionLabel", nutrition.portionLabel()).param("kcal", nutrition.kcal())
                .param("protein", nutrition.proteinG()).param("carbs", nutrition.carbsG())
                .param("fat", nutrition.fatG())
                .query(DiaryRepository::toEntry)
                .optional();
    }

    /** True if an entry of this user was deleted. */
    public boolean delete(UUID userId, long entryId) {
        return jdbc.sql("DELETE FROM diary_entries WHERE id = :id AND user_id = :userId")
                .param("id", entryId)
                .param("userId", userId)
                .update() > 0;
    }

    private static DiaryEntryResponse toEntry(ResultSet rs, int rowNum) throws SQLException {
        return new DiaryEntryResponse(rs.getLong("id"), rs.getObject("entry_date", LocalDate.class),
                rs.getString("meal"), nullableLong(rs, "food_id"), nullableLong(rs, "portion_id"),
                rs.getBigDecimal("quantity"), rs.getBigDecimal("amount"), rs.getString("food_name"),
                rs.getString("portion_label"), rs.getBigDecimal("kcal"), rs.getBigDecimal("protein_g"),
                rs.getBigDecimal("carbs_g"), rs.getBigDecimal("fat_g"));
    }

    private static Long nullableLong(ResultSet rs, String column) throws SQLException {
        long value = rs.getLong(column);
        return rs.wasNull() ? null : value;
    }
}
