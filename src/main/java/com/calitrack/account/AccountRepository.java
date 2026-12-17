package com.calitrack.account;

import java.util.UUID;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
public class AccountRepository {

    private final JdbcClient jdbc;

    public AccountRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    /** Every user-owned table cascades from users(id) (V2), so one delete removes the whole account. */
    public boolean deleteUser(UUID userId) {
        return jdbc.sql("DELETE FROM users WHERE id = :id")
                .param("id", userId)
                .update() > 0;
    }
}
