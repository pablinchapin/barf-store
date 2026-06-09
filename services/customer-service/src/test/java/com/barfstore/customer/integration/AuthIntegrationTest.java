package com.barfstore.customer.integration;

import static org.assertj.core.api.Assertions.assertThat;

import com.barfstore.customer.BaseIntegrationTest;
import com.barfstore.customer.dto.request.LoginRequest;
import com.barfstore.customer.dto.request.RefreshTokenRequest;
import com.barfstore.customer.dto.request.RegisterRequest;
import com.barfstore.customer.dto.response.AuthResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;

@DisplayName("Auth — Integration Tests")
public class AuthIntegrationTest extends BaseIntegrationTest {

  @Autowired
  private TestRestTemplate rest;
  @Autowired private JdbcTemplate jdbc;

  // Clean relevant tables before each test so tests are fully independent
  @BeforeEach
  void cleanDb() {
    jdbc.execute("DELETE FROM refresh_tokens");
    jdbc.execute("DELETE FROM customers");
  }

  // ── Register ──────────────────────────────────────────────────────

  @Test
  @DisplayName("POST /auth/register → 201 with tokens and customer payload")
  void register_success() {
    var request = new RegisterRequest(
        "john@example.com", "password123", "John", "Doe", "+502 1234 5678"
    );

    ResponseEntity<AuthResponse> response = rest.postForEntity(
        baseUrl() + "/auth/register", request, AuthResponse.class
    );

    assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CREATED);

    AuthResponse body = response.getBody();
    assertThat(body).isNotNull();
    assertThat(body.accessToken()).isNotBlank();
    assertThat(body.refreshToken()).isNotBlank();
    assertThat(body.expiresIn()).isPositive();
    assertThat(body.customer().email()).isEqualTo("john@example.com");
    assertThat(body.customer().firstName()).isEqualTo("John");
    assertThat(body.customer().id()).isNotNull();
  }

  @Test
  @DisplayName("POST /auth/register → 409 when email already exists")
  void register_conflict_whenEmailTaken() {
    var request = new RegisterRequest(
        "duplicate@example.com", "password123", "Jane", "Doe", null
    );

    // First registration succeeds
    rest.postForEntity(baseUrl() + "/auth/register", request, AuthResponse.class);

    // Second registration with same email must fail
    ResponseEntity<String> conflict = rest.postForEntity(
        baseUrl() + "/auth/register", request, String.class
    );

    assertThat(conflict.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
  }

  @Test
  @DisplayName("POST /auth/register → 400 when required fields missing")
  void register_badRequest_whenInvalidPayload() {
    // Missing firstName, lastName, password too short
    var request = new RegisterRequest("bad", "short", "", "", null);

    ResponseEntity<String> response = rest.postForEntity(
        baseUrl() + "/auth/register", request, String.class
    );

    assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
  }

  // ── Login ─────────────────────────────────────────────────────────
  @Test
  @DisplayName("POST /auth/login → 200 with valid tokens")
  void login_success() {
    // Arrange: register first
    registerUser("login@example.com", "password123", "Login", "User");

    var request = new LoginRequest("login@example.com", "password123");

    ResponseEntity<AuthResponse> response = rest.postForEntity(
        baseUrl() + "/auth/login", request, AuthResponse.class
    );

    assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
    assertThat(response.getBody()).isNotNull();
    assertThat(response.getBody().accessToken()).isNotBlank();
    assertThat(response.getBody().customer().email()).isEqualTo("login@example.com");
  }

  @Test
  @DisplayName("POST /auth/login → 401 with wrong password")
  void login_unauthorized_wrongPassword() {
    registerUser("pw@example.com", "correctpassword", "Test", "User");

    var request = new LoginRequest("pw@example.com", "wrongpassword");

    ResponseEntity<String> response = rest.postForEntity(
        baseUrl() + "/auth/login", request, String.class
    );

    assertThat(response.getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
  }

  @Test
  @DisplayName("POST /auth/login → 401 when email not found")
  void login_unauthorized_emailNotFound() {
    var request = new LoginRequest("nobody@example.com", "password123");

    ResponseEntity<String> response = rest.postForEntity(
        baseUrl() + "/auth/login", request, String.class
    );

    assertThat(response.getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
  }

  // ── Refresh ───────────────────────────────────────────────────────
  @Test
  @DisplayName("POST /auth/refresh → 200 with new access token (token rotation)")
  void refresh_success_andRotatesToken() {
    AuthResponse registered = registerUser("refresh@example.com", "password123", "Refresh", "User");
    String originalRefreshToken = registered.refreshToken();

    var request = new RefreshTokenRequest(originalRefreshToken);

    ResponseEntity<AuthResponse> response = rest.postForEntity(
        baseUrl() + "/auth/refresh", request, AuthResponse.class
    );

    assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);

    AuthResponse body = response.getBody();
    assertThat(body).isNotNull();
    assertThat(body.accessToken()).isNotBlank();

    // Token rotation: the new refresh token must differ from the original
    assertThat(body.refreshToken()).isNotEqualTo(originalRefreshToken);
  }

  @Test
  @DisplayName("POST /auth/refresh → 401 when refresh token already used (rotation enforced)")
  void refresh_unauthorized_whenTokenAlreadyRotated() {
    AuthResponse registered = registerUser("rotate@example.com", "password123", "Rotate", "User");
    String refreshToken = registered.refreshToken();

    // First refresh — valid
    rest.postForEntity(
        baseUrl() + "/auth/refresh",
        new RefreshTokenRequest(refreshToken),
        AuthResponse.class
    );

    // Second refresh with same token — must be rejected (it was revoked on first use)
    ResponseEntity<String> response = rest.postForEntity(
        baseUrl() + "/auth/refresh",
        new RefreshTokenRequest(refreshToken),
        String.class
    );

    assertThat(response.getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
  }

  @Test
  @DisplayName("POST /auth/refresh → 401 with invalid token")
  void refresh_unauthorized_invalidToken() {
    var request = new RefreshTokenRequest("not-a-real-token");

    ResponseEntity<String> response = rest.postForEntity(
        baseUrl() + "/auth/refresh", request, String.class
    );

    assertThat(response.getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
  }

  // ── Helper ────────────────────────────────────────────────────────
  private AuthResponse registerUser(String email, String password, String firstName, String lastName) {
    var request = new RegisterRequest(email, password, firstName, lastName, null);
    ResponseEntity<AuthResponse> response = rest.postForEntity(
        baseUrl() + "/auth/register", request, AuthResponse.class
    );
    assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CREATED);
    return response.getBody();
  }

}
