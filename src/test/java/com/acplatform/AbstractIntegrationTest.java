package com.acplatform;

import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.utility.DockerImageName;

/**
 * Base for full-context integration tests.
 *
 * <p>Spins up a single Postgres 16 container with the pgvector extension
 * pre-installed so the V5 migration ({@code CREATE EXTENSION vector})
 * succeeds. The container is shared across tests in the same JVM via the
 * static {@code @Container} field.</p>
 *
 * <p>The JDBC URL gets {@code stringtype=unspecified} appended so the
 * driver lets Postgres parse {@code String} parameters into native types
 * (e.g. {@code inet} for {@code refresh_token.ip_address}).</p>
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
@Testcontainers
public abstract class AbstractIntegrationTest {

    private static final DockerImageName PG_IMAGE = DockerImageName
        .parse("pgvector/pgvector:pg16")
        .asCompatibleSubstituteFor("postgres");

    @Container
    @SuppressWarnings("resource")
    protected static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>(PG_IMAGE)
        .withDatabaseName("acplatform")
        .withUsername("acplatform")
        .withPassword("acplatform")
        .withReuse(true);

    @DynamicPropertySource
    static void registerDatasource(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url",
            () -> POSTGRES.getJdbcUrl() + "?stringtype=unspecified");
        registry.add("spring.datasource.username", POSTGRES::getUsername);
        registry.add("spring.datasource.password", POSTGRES::getPassword);
    }
}
