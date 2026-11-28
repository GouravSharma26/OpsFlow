package com.opsflow.common.ids;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Year;

/**
 * Concurrency-safe PostgreSQL request key generator backed by {@code request_key_counters}.
 */
@Component
public class PostgresRequestKeyGenerator implements RequestKeyGenerator {

    private static final String NEXT_KEY_SQL = """
            INSERT INTO request_key_counters (year, last_value)
            VALUES (?, 1)
            ON CONFLICT (year) DO UPDATE
                SET last_value = request_key_counters.last_value + 1
            RETURNING last_value
            """;

    private final JdbcTemplate jdbcTemplate;
    private final Clock clock;

    public PostgresRequestKeyGenerator(JdbcTemplate jdbcTemplate, Clock clock) {
        this.jdbcTemplate = jdbcTemplate;
        this.clock = clock;
    }

    @Override
    @Transactional
    public String nextKey() {
        int currentYear = Year.now(clock).getValue();
        Long sequence = jdbcTemplate.queryForObject(NEXT_KEY_SQL, Long.class, currentYear);
        if (sequence == null) {
            throw new IllegalStateException("Failed to generate request key sequence");
        }
        return String.format("OPS-%d-%05d", currentYear, sequence);
    }
}
