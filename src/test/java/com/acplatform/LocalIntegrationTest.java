package com.acplatform;

import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

/**
 * Base for integration tests that run against the local Docker Compose
 * Postgres instance (localhost:5432) instead of spinning up a Testcontainers
 * container.
 *
 * <p>Requires the database to be running: {@code docker compose up -d db}
 * from the project root. Uses the {@code local-it} Spring profile which
 * provides hardcoded connection details matching the compose service.</p>
 *
 * <p>Use this base class when Testcontainers cannot connect to the Docker
 * daemon (e.g. Docker Desktop on Windows with named-pipe restrictions).</p>
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("local-it")
public abstract class LocalIntegrationTest {
}
