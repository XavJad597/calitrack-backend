package com.calitrack.profile;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/** Writes the onboarding result: profile (upsert), a new nutrition goal and the first weigh-in. */
@Repository
public class ProfileRepository {

    private final JdbcClient jdbc;

    public ProfileRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    public void upsertProfile(UUID userId, String sex, LocalDate dateOfBirth, BigDecimal heightCm,
            String activityLevel, String objective) {
        jdbc.sql("""
                INSERT INTO profiles (user_id, sex, date_of_birth, height_cm, activity_level, objective, updated_at)
                VALUES (:userId, :sex, :dob, :height, :activity, :objective, now())
                ON CONFLICT (user_id) DO UPDATE SET
                    sex = EXCLUDED.sex, date_of_birth = EXCLUDED.date_of_birth, height_cm = EXCLUDED.height_cm,
                    activity_level = EXCLUDED.activity_level, objective = EXCLUDED.objective, updated_at = now()
                """)
                .param("userId", userId).param("sex", sex).param("dob", dateOfBirth).param("height", heightCm)
                .param("activity", activityLevel).param("objective", objective)
                .update();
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

    public void insertWeight(UUID userId, LocalDate measuredOn, BigDecimal weightKg) {
        jdbc.sql("INSERT INTO weight_measurements (user_id, measured_on, weight_kg) VALUES (:userId, :on, :kg)")
                .param("userId", userId).param("on", measuredOn).param("kg", weightKg)
                .update();
    }
}
