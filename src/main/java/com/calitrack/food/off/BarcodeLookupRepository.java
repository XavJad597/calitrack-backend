package com.calitrack.food.off;

import java.time.Duration;
import java.time.OffsetDateTime;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/** Remembers barcodes OFF could not give us, so repeated scans do not use up the shared OFF request budget. */
@Repository
public class BarcodeLookupRepository {

    public static final String NOT_FOUND = "NOT_FOUND";
    public static final String INCOMPLETE = "INCOMPLETE";

    private final JdbcClient jdbc;

    public BarcodeLookupRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    public boolean hasRecentMiss(String barcode, Duration maxAge) {
        return jdbc.sql("""
                SELECT count(*) FROM barcode_lookups WHERE barcode = :barcode AND checked_at > :since
                """)
                .param("barcode", barcode)
                .param("since", OffsetDateTime.now().minus(maxAge))
                .query(Long.class)
                .single() > 0;
    }

    public void rememberMiss(String barcode, String status) {
        jdbc.sql("""
                INSERT INTO barcode_lookups (barcode, status) VALUES (:barcode, :status)
                ON CONFLICT (barcode) DO UPDATE SET status = EXCLUDED.status, checked_at = now()
                """)
                .param("barcode", barcode)
                .param("status", status)
                .update();
    }
}
