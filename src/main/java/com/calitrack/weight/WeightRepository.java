package com.calitrack.weight;

import java.math.BigDecimal;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/** Every query is scoped to the user id from the token. */
@Repository
public class WeightRepository {

    private final JdbcClient jdbc;

    public WeightRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    /** Newest first; several weigh-ins on one day stay in the order they were added. */
    public List<WeightResponse> findAll(UUID userId) {
        return jdbc.sql("""
                SELECT id, measured_on, weight_kg, note
                FROM weight_measurements
                WHERE user_id = :userId
                ORDER BY measured_on DESC, id DESC
                """)
                .param("userId", userId)
                .query(WeightRepository::toWeight)
                .list();
    }

    public WeightResponse insert(UUID userId, LocalDate measuredOn, BigDecimal weightKg, String note) {
        return jdbc.sql("""
                INSERT INTO weight_measurements (user_id, measured_on, weight_kg, note)
                VALUES (:userId, :on, :kg, :note)
                RETURNING id, measured_on, weight_kg, note
                """)
                .param("userId", userId).param("on", measuredOn).param("kg", weightKg).param("note", note)
                .query(WeightRepository::toWeight)
                .single();
    }

    /** True if a weigh-in of this user was deleted. */
    public boolean delete(UUID userId, long id) {
        return jdbc.sql("DELETE FROM weight_measurements WHERE id = :id AND user_id = :userId")
                .param("id", id)
                .param("userId", userId)
                .update() > 0;
    }

    private static WeightResponse toWeight(ResultSet rs, int rowNum) throws SQLException {
        return new WeightResponse(rs.getLong("id"), rs.getObject("measured_on", LocalDate.class),
                rs.getBigDecimal("weight_kg"), rs.getString("note"));
    }
}
