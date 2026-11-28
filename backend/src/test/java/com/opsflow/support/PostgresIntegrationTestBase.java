package com.opsflow.support;

import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.PostgreSQLContainer;

/**
 * Shared PostgreSQL 16 Testcontainers base for integration tests.
 */
public abstract class PostgresIntegrationTestBase {

    private static final PostgreSQLContainer<?> POSTGRES =
            new PostgreSQLContainer<>("postgres:16-alpine")
                    .withDatabaseName("opsflow_test")
                    .withUsername("opsflow_test")
                    .withPassword("opsflow_test");

    static {
        POSTGRES.start();
    }

    @DynamicPropertySource
    static void configureDatasource(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", POSTGRES::getJdbcUrl);
        registry.add("spring.datasource.username", POSTGRES::getUsername);
        registry.add("spring.datasource.password", POSTGRES::getPassword);
        registry.add("app.auth.signing-secret", () -> "test-only-signing-secret-must-be-at-least-32-bytes-long");
        registry.add("app.auth.cookie-secure", () -> "false");
    }
}
