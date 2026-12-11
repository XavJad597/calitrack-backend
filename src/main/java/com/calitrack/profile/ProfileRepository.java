package com.calitrack.profile;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Optional;
import java.util.UUID;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/** Reads the profile and writes the onboarding result: profile (upsert) and the first weigh-in. */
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

    public void insertWeight(UUID userId, LocalDate measuredOn, BigDecimal weightKg) {
        jdbc.sql("INSERT INTO weight_measurements (user_id, measured_on, weight_kg) VALUES (:userId, :on, :kg)")
                .param("userId", userId).param("on", measuredOn).param("kg", weightKg)
                .update();
    }

    public record ProfileRow(String displayName, String sex, LocalDate dateOfBirth, BigDecimal heightCm,
            String activityLevel, String objective) {
    }

    public Optional<ProfileRow> findProfile(UUID userId) {
        return jdbc.sql("""
                SELECT display_name, sex, date_of_birth, height_cm, activity_level, objective
                FROM profiles WHERE user_id = :userId
                """)
                .param("userId", userId)
                .query((rs, n) -> new ProfileRow(rs.getString("display_name"), rs.getString("sex"),
                        rs.getObject("date_of_birth", LocalDate.class), rs.getBigDecimal("height_cm"),
                        rs.getString("activity_level"), rs.getString("objective")))
                .optional();
    }

    public Optional<BigDecimal> findLatestWeightKg(UUID userId) {
        return jdbc.sql("""
                SELECT weight_kg FROM weight_measurements
                WHERE user_id = :userId ORDER BY measured_on DESC, id DESC LIMIT 1
                """)
                .param("userId", userId)
                .query(BigDecimal.class)
                .optional();
    }
}
