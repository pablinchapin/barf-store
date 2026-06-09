package com.barfstore.pet;

import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import java.nio.charset.StandardCharsets;
import java.util.Date;
import javax.crypto.SecretKey;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

/**
 * Shared base for all pet-service integration tests.
 *
 * <p>Exercises the full security filter chain — no mocking, no @WithMockUser.
 * Tests generate real JWTs signed with the test secret and send both:
 *   - Authorization: Bearer <token>  → processed by JwtAuthenticationFilter
 *   - X-User-Id: <customerId>        → simulates gateway header enrichment
 *
 * <p>Single PostgreSQL container shared across all subclasses (once per JVM run).
 * Flyway migrations run automatically on startup.
 * Static block ensures correct Docker socket resolution on macOS with Colima/OrbStack.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Testcontainers
public abstract class BaseIntegrationTest {

  // ── Test JWT config — must match application-test.yml ────────────
  protected static final String TEST_SECRET =
      "test-secret-key-must-be-at-least-256-bits-long-for-hmac-sha";
  protected static final Long   TEST_CUSTOMER_ID = 1L;
  protected static final Long   TEST_ADMIN_ID    = 99L;
  protected static final String ROLE_CUSTOMER    = "CUSTOMER";
  protected static final String ROLE_ADMIN       = "ADMIN";

  // ── Docker socket fix for Colima / OrbStack on macOS ─────────────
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
          .withDatabaseName("pet_db_test")
          .withUsername("test")
          .withPassword("test");

  @DynamicPropertySource
  static void overrideProperties(DynamicPropertyRegistry registry) {
    registry.add("spring.datasource.url",      POSTGRES::getJdbcUrl);
    registry.add("spring.datasource.username", POSTGRES::getUsername);
    registry.add("spring.datasource.password", POSTGRES::getPassword);
    // Override JWT secret so generated test tokens are valid
    registry.add("barf.security.jwt.secret",   () -> TEST_SECRET);
  }

  @LocalServerPort
  protected int port;

  @Autowired
  protected TestRestTemplate rest;

  @Autowired
  protected org.springframework.jdbc.core.JdbcTemplate jdbc;

  protected String baseUrl() {
    return "http://localhost:" + port;
  }

  // ── JWT helpers ───────────────────────────────────────────────────

  /**
   * Generates a signed JWT mirroring exactly what customer-service JwtServiceImpl produces:
   *   subject = customerId.toString()
   *   claim   = email
   *   claim   = role
   *   claim   = type = "access"
   */
  protected String generateToken(Long customerId, String role) {
    SecretKey key = Keys.hmacShaKeyFor(TEST_SECRET.getBytes(StandardCharsets.UTF_8));
    Date now = new Date();
    return Jwts.builder()
        .subject(customerId.toString())
        .claim("email", "test-" + customerId + "@barfstore.com")
        .claim("role", role)
        .claim("type", "access")
        .issuedAt(now)
        .expiration(new Date(now.getTime() + 3_600_000))
        .signWith(key)
        .compact();
  }

  /** HttpHeaders with Authorization + X-User-Id for a CUSTOMER. */
  protected HttpHeaders customerHeaders() {
    return buildHeaders(TEST_CUSTOMER_ID, ROLE_CUSTOMER);
  }

  /** HttpHeaders with Authorization + X-User-Id for an ADMIN. */
  protected HttpHeaders adminHeaders() {
    return buildHeaders(TEST_ADMIN_ID, ROLE_ADMIN);
  }

  /** Wraps a request body with customer auth headers. */
  protected <T> HttpEntity<T> customerRequest(T body) {
    return new HttpEntity<>(body, customerHeaders());
  }

  /** Wraps a request body with admin auth headers. */
  protected <T> HttpEntity<T> adminRequest(T body) {
    return new HttpEntity<>(body, adminHeaders());
  }

  /** Wraps a null body with customer headers (for GET / DELETE). */
  protected HttpEntity<Void> customerRequest() {
    return new HttpEntity<>(customerHeaders());
  }

  /** Wraps a null body with admin headers (for GET / DELETE). */
  protected HttpEntity<Void> adminRequest() {
    return new HttpEntity<>(adminHeaders());
  }

  // ── private ───────────────────────────────────────────────────────

  private HttpHeaders buildHeaders(Long userId, String role) {
    HttpHeaders headers = new HttpHeaders();
    headers.setBearerAuth(generateToken(userId, role));
    headers.set("X-User-Id",    userId.toString());
    headers.set("X-User-Role",  role);
    headers.set("Content-Type", "application/json");
    return headers;
  }
}
