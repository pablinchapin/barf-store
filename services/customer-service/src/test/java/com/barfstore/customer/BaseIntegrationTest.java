package com.barfstore.customer;

import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

/**
 * Shared base for all integration tests.
 * Key decisions:
 *  - @SpringBootTest(RANDOM_PORT): starts the full application context on a
 *    random port so tests are isolated from each other and from dev servers.
 *  - static @Container: Testcontainers starts the PostgreSQL container ONCE
 *    per JVM run and reuses it across all subclasses — much faster than
 *    starting a new container per test class.
 *  - @DynamicPropertySource: overrides the datasource config at runtime so
 *    Spring connects to the container instead of the configured DB URL.
 *  - Flyway runs automatically on startup, so every test runs against a
 *    fully migrated real schema — same as production.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Testcontainers
public abstract class BaseIntegrationTest {

  @Container
  @SuppressWarnings("resource")
  static final PostgreSQLContainer<?> POSTGRES =
      new PostgreSQLContainer<>("postgres:16-alpine")
          .withDatabaseName("customers_db_test")
          .withUsername("test")
          .withPassword("test");

  @DynamicPropertySource
  static void overrideDataSourceProperties(DynamicPropertyRegistry registry) {
    registry.add("spring.datasource.url",      POSTGRES::getJdbcUrl);
    registry.add("spring.datasource.username", POSTGRES::getUsername);
    registry.add("spring.datasource.password", POSTGRES::getPassword);
  }

  @LocalServerPort
  protected int port;

  protected String baseUrl() {
    return "http://localhost:" + port;
  }

}
