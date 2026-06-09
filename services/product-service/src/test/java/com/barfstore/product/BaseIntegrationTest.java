package com.barfstore.product;

import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

/**
 * Shared base for all product-service integration tests.
 *
 * <p>- Single PostgreSQL container starts once per JVM run, shared across all subclasses. - Flyway
 * migrations run automatically on startup — tests always run against a fully migrated real schema
 * including the animal_type seed data. - Static block sets DOCKER_HOST before Testcontainers
 * initialises its client, ensuring correct socket resolution on macOS with Colima/OrbStack.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Testcontainers
public abstract class BaseIntegrationTest {

  static {
    String home = System.getProperty("user.home");
    String colimaSocket = "unix://" + home + "/.colima/default/docker.sock";
    if (System.getenv("DOCKER_HOST") == null) {
      System.setProperty("DOCKER_HOST", colimaSocket);
    }
  }

  @Container
  @SuppressWarnings("resource")
  static final PostgreSQLContainer<?> POSTGRES =
      new PostgreSQLContainer<>("postgres:16-alpine")
          .withDatabaseName("products_db_test")
          .withUsername("test")
          .withPassword("test");

  @DynamicPropertySource
  static void overrideDataSourceProperties(DynamicPropertyRegistry registry) {
    registry.add("spring.datasource.url", POSTGRES::getJdbcUrl);
    registry.add("spring.datasource.username", POSTGRES::getUsername);
    registry.add("spring.datasource.password", POSTGRES::getPassword);
  }

  @LocalServerPort protected int port;

  protected String baseUrl() {
    return "http://localhost:" + port;
  }
}
