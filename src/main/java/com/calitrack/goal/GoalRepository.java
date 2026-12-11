package com.calitrack.goal;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Optional;
import java.util.UUID;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

import com.calitrack.profile.CalorieCalculator;

/** Goals are append-only history: the newest row of a user is the active goal. */
@Repository
public class GoalRepository {

    /** The active goal plus what the calorie floor depends on (sex) and what an adjustment must carry over. */
    public record CurrentGoal(LocalDate effectiveFrom, int suggestedKcal, int targetKcal, int proteinG, int carbsG,
            int fatG, BigDecimal weightKgUsed, String calcVersion, String sex) {
    }

    private final JdbcClient jdbc;

    public GoalRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    public void insertGoal(UUID userId, LocalDate effectiveFrom, int suggestedKcal, int targetKcal,
            CalorieCalculator.Macros macros, BigDecimal weightKgUsed, String calcVersion) {
        jdbc.sql("""
                INSERT INTO nutrition_goals (user_id, effective_from, suggested_kcal, target_kcal, protein_g, carbs_g,
                                             fat_g, weight_kg_used, calc_version)
                VALUES (:userId, :from, :suggested, :target, :p, :c, :f, :weight, :version)
                """)
                .param("userId", userId).param("from", effectiveFrom).param("suggested", suggestedKcal)
                .param("target", targetKcal).param("p", macros.proteinG()).param("c", macros.carbsG())
                .param("f", macros.fatG()).param("weight", weightKgUsed).param("version", calcVersion)
                .update();
    }

    public Optional<CurrentGoal> findCurrent(UUID userId) {
        return jdbc.sql("""
                SELECT g.effective_from, g.suggested_kcal, g.target_kcal, g.protein_g, g.carbs_g, g.fat_g,
                       g.weight_kg_used, g.calc_version, lower(p.sex) AS sex
                FROM nutrition_goals g JOIN profiles p ON p.user_id = g.user_id
                WHERE g.user_id = :userId
                ORDER BY g.effective_from DESC, g.id DESC
                LIMIT 1
                """)
                .param("userId", userId)
                .query((rs, n) -> new CurrentGoal(rs.getObject("effective_from", LocalDate.class),
                        rs.getInt("suggested_kcal"), rs.getInt("target_kcal"), rs.getInt("protein_g"),
                        rs.getInt("carbs_g"), rs.getInt("fat_g"), rs.getBigDecimal("weight_kg_used"),
                        rs.getString("calc_version"), rs.getString("sex")))
                .optional();
    }
}
