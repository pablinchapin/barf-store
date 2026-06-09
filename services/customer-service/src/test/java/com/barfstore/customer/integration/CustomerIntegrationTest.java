package com.barfstore.customer.integration;

import static org.assertj.core.api.Assertions.assertThat;

import com.barfstore.customer.BaseIntegrationTest;
import com.barfstore.customer.dto.request.ChangePasswordRequest;
import com.barfstore.customer.dto.request.LoginRequest;
import com.barfstore.customer.dto.request.RegisterRequest;
import com.barfstore.customer.dto.request.UpdateProfileRequest;
import com.barfstore.customer.dto.response.AuthResponse;
import com.barfstore.customer.dto.response.CustomerResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;

@DisplayName("Customer Profile — Integration Tests")
public class CustomerIntegrationTest extends BaseIntegrationTest {

  @Autowired
  private TestRestTemplate rest;
  @Autowired private JdbcTemplate jdbc;

  @BeforeEach
  void cleanDb() {
    jdbc.execute("DELETE FROM refresh_tokens");
    jdbc.execute("DELETE FROM addresses");
    jdbc.execute("DELETE FROM customers");
  }

  // ── GET /me ───────────────────────────────────────────────────────

  @Test
  @DisplayName("GET /me → 200 with customer profile")
  void getProfile_success() {
    String token = registerAndLogin("profile@example.com", "password123", "Profile", "User");

    ResponseEntity<CustomerResponse> response = rest.exchange(
        baseUrl() + "/me",
        HttpMethod.GET,
        withAuth(token),
        CustomerResponse.class
    );

    assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);

    CustomerResponse body = response.getBody();
    assertThat(body).isNotNull();
    assertThat(body.email()).isEqualTo("profile@example.com");
    assertThat(body.firstName()).isEqualTo("Profile");
    assertThat(body.active()).isTrue();
  }

  @Test
  @DisplayName("GET /me → 403 without token")
  void getProfile_forbidden_withoutToken() {
    ResponseEntity<String> response = rest.getForEntity(
        baseUrl() + "/me", String.class
    );

    assertThat(response.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
  }

  // ── PUT /me ───────────────────────────────────────────────────────
  @Test
  @DisplayName("PUT /me → 200 and updates only provided fields")
  void updateProfile_success_partialUpdate() {
    String token = registerAndLogin("update@example.com", "password123", "Old", "Name");

    var request = new UpdateProfileRequest("New", null, "+502 9999 0000");

    ResponseEntity<CustomerResponse> response = rest.exchange(
        baseUrl() + "/me",
        HttpMethod.PUT,
        withAuth(token, request),
        CustomerResponse.class
    );

    assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);

    CustomerResponse body = response.getBody();
    assertThat(body).isNotNull();
    assertThat(body.firstName()).isEqualTo("New");
    assertThat(body.lastName()).isEqualTo("Name");    // unchanged — was null in request
    assertThat(body.phone()).isEqualTo("+502 9999 0000");
  }

  // ── POST /me/change-password ──────────────────────────────────────
  @Test
  @DisplayName("POST /me/change-password → 204 then old password rejected")
  void changePassword_success_thenOldPasswordRejected() {
    String token = registerAndLogin("changepw@example.com", "oldpassword", "Change", "Pw");

    var changeRequest = new ChangePasswordRequest("oldpassword", "newpassword123");

    ResponseEntity<Void> changeResponse = rest.exchange(
        baseUrl() + "/me/change-password",
        HttpMethod.POST,
        withAuth(token, changeRequest),
        Void.class
    );

    assertThat(changeResponse.getStatusCode()).isEqualTo(HttpStatus.NO_CONTENT);

    // Old password must now be rejected
    ResponseEntity<String> loginWithOld = rest.postForEntity(
        baseUrl() + "/auth/login",
        new LoginRequest("changepw@example.com", "oldpassword"),
        String.class
    );
    assertThat(loginWithOld.getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);

    // New password must work
    ResponseEntity<AuthResponse> loginWithNew = rest.postForEntity(
        baseUrl() + "/auth/login",
        new LoginRequest("changepw@example.com", "newpassword123"),
        AuthResponse.class
    );
    assertThat(loginWithNew.getStatusCode()).isEqualTo(HttpStatus.OK);
  }

  @Test
  @DisplayName("POST /me/change-password → 401 when current password wrong")
  void changePassword_unauthorized_wrongCurrentPassword() {
    String token = registerAndLogin("badpw@example.com", "correctpassword", "Bad", "Pw");

    var request = new ChangePasswordRequest("wrongcurrentpassword", "newpassword123");

    ResponseEntity<String> response = rest.exchange(
        baseUrl() + "/me/change-password",
        HttpMethod.POST,
        withAuth(token, request),
        String.class
    );

    assertThat(response.getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
  }

  // ── Helpers ───────────────────────────────────────────────────────
  private String registerAndLogin(String email, String password, String firstName, String lastName) {
    rest.postForEntity(
        baseUrl() + "/auth/register",
        new RegisterRequest(email, password, firstName, lastName, null),
        AuthResponse.class
    );
    ResponseEntity<AuthResponse> login = rest.postForEntity(
        baseUrl() + "/auth/login",
        new LoginRequest(email, password),
        AuthResponse.class
    );
    assertThat(login.getBody()).isNotNull();
    return login.getBody().accessToken();
  }

  private HttpEntity<Void> withAuth(String token) {
    HttpHeaders headers = new HttpHeaders();
    headers.setBearerAuth(token);
    return new HttpEntity<>(headers);
  }

  private <T> HttpEntity<T> withAuth(String token, T body) {
    HttpHeaders headers = new HttpHeaders();
    headers.setBearerAuth(token);
    headers.setContentType(MediaType.APPLICATION_JSON);
    return new HttpEntity<>(body, headers);
  }

}
