package com.barfstore.customer.integration;

import static org.assertj.core.api.Assertions.assertThat;

import com.barfstore.customer.BaseIntegrationTest;
import com.barfstore.customer.dto.request.AddressRequest;
import com.barfstore.customer.dto.request.LoginRequest;
import com.barfstore.customer.dto.request.RegisterRequest;
import com.barfstore.customer.dto.response.AddressResponse;
import com.barfstore.customer.dto.response.AuthResponse;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;

@DisplayName("Address — Integration Tests")
public class AddressIntegrationTest extends BaseIntegrationTest {

  @Autowired
  private TestRestTemplate rest;
  @Autowired private JdbcTemplate jdbc;

  private String token;   // fresh token per test

  @BeforeEach
  void setUp() {
    jdbc.execute("DELETE FROM refresh_tokens");
    jdbc.execute("DELETE FROM addresses");
    jdbc.execute("DELETE FROM customers");
    token = registerAndLogin("addr@example.com", "password123", "Addr", "User");
  }

  // ── POST /me/addresses ────────────────────────────────────────────

  @Test
  @DisplayName("POST /me/addresses → 201 creates address")
  void addAddress_success() {
    var request = new AddressRequest("Home", "5a Avenida 10-50", "Guatemala City",
        "Guatemala", "01001", "GT", false);

    ResponseEntity<AddressResponse> response = rest.exchange(
        baseUrl() + "/me/addresses",
        HttpMethod.POST,
        withAuth(token, request),
        AddressResponse.class
    );

    assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CREATED);

    AddressResponse body = response.getBody();
    assertThat(body).isNotNull();
    assertThat(body.id()).isNotNull();
    assertThat(body.street()).isEqualTo("5a Avenida 10-50");
    assertThat(body.city()).isEqualTo("Guatemala City");
    assertThat(body.country()).isEqualTo("GT");
    assertThat(body.isDefault()).isFalse();
  }

  @Test
  @DisplayName("POST /me/addresses → first address created as default becomes default")
  void addAddress_markedAsDefault() {
    var request = new AddressRequest("Home", "1a Calle 1-00", "Antigua",
        "Sacatepéquez", "03001", "GT", true);

    ResponseEntity<AddressResponse> response = rest.exchange(
        baseUrl() + "/me/addresses",
        HttpMethod.POST,
        withAuth(token, request),
        AddressResponse.class
    );

    assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CREATED);
    assertThat(response.getBody().isDefault()).isTrue();
  }

  // ── GET /me/addresses ─────────────────────────────────────────────
  @Test
  @DisplayName("GET /me/addresses → 200 returns all addresses for customer")
  void getAddresses_success() {
    addAddress(token, "Home",  "Street A", "City A", "GT", false);
    addAddress(token, "Work",  "Street B", "City B", "GT", false);

    ResponseEntity<List<AddressResponse>> response = rest.exchange(
        baseUrl() + "/me/addresses",
        HttpMethod.GET,
        withAuth(token),
        new ParameterizedTypeReference<>() {}
    );

    assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
    assertThat(response.getBody()).hasSize(2);
  }

  @Test
  @DisplayName("GET /me/addresses → customer only sees their own addresses")
  void getAddresses_isolatedPerCustomer() {
    // Add address for customer A
    addAddress(token, "Home", "Customer A Street", "City A", "GT", false);

    // Register customer B and add their own address
    String tokenB = registerAndLogin("other@example.com", "password123", "Other", "User");
    addAddress(tokenB, "Home", "Customer B Street", "City B", "GT", false);

    // Customer A must only see their own address
    ResponseEntity<List<AddressResponse>> response = rest.exchange(
        baseUrl() + "/me/addresses",
        HttpMethod.GET,
        withAuth(token),
        new ParameterizedTypeReference<>() {}
    );

    assertThat(response.getBody()).hasSize(1);
    assertThat(response.getBody().get(0).street()).isEqualTo("Customer A Street");
  }

  // ── PUT /me/addresses/{id} ────────────────────────────────────────
  @Test
  @DisplayName("PUT /me/addresses/{id} → 200 updates address fields")
  void updateAddress_success() {
    AddressResponse created = addAddress(token, "Home", "Old Street", "Old City", "GT", false);

    var update = new AddressRequest("Work", "New Street", "New City", null, null, "GT", null);

    ResponseEntity<AddressResponse> response = rest.exchange(
        baseUrl() + "/me/addresses/" + created.id(),
        HttpMethod.PUT,
        withAuth(token, update),
        AddressResponse.class
    );

    assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
    assertThat(response.getBody().label()).isEqualTo("Work");
    assertThat(response.getBody().street()).isEqualTo("New Street");
    assertThat(response.getBody().city()).isEqualTo("New City");
  }

  // ── DELETE /me/addresses/{id} ─────────────────────────────────────
  @Test
  @DisplayName("DELETE /me/addresses/{id} → 204 removes address")
  void deleteAddress_success() {
    AddressResponse created = addAddress(token, "Home", "Delete Me", "City", "GT", false);

    ResponseEntity<Void> deleteResponse = rest.exchange(
        baseUrl() + "/me/addresses/" + created.id(),
        HttpMethod.DELETE,
        withAuth(token),
        Void.class
    );

    assertThat(deleteResponse.getStatusCode()).isEqualTo(HttpStatus.NO_CONTENT);

    // Confirm it is gone
    ResponseEntity<List<AddressResponse>> list = rest.exchange(
        baseUrl() + "/me/addresses",
        HttpMethod.GET,
        withAuth(token),
        new ParameterizedTypeReference<>() {}
    );
    assertThat(list.getBody()).isEmpty();
  }

  @Test
  @DisplayName("DELETE /me/addresses/{id} → 404 when address belongs to another customer")
  void deleteAddress_notFound_whenCrossCustomer() {
    // Customer B creates an address
    String tokenB = registerAndLogin("cross@example.com", "password123", "Cross", "User");
    AddressResponse addressB = addAddress(tokenB, "Home", "B Street", "B City", "GT", false);

    // Customer A tries to delete customer B's address — must get 404
    ResponseEntity<String> response = rest.exchange(
        baseUrl() + "/me/addresses/" + addressB.id(),
        HttpMethod.DELETE,
        withAuth(token),
        String.class
    );

    assertThat(response.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
  }

  // ── PATCH /me/addresses/{id}/default ─────────────────────────────
  @Test
  @DisplayName("PATCH /me/addresses/{id}/default → only one address is default at a time")
  void setDefault_replacesExistingDefault() {
    AddressResponse first  = addAddress(token, "Home", "First",  "City", "GT", true);
    AddressResponse second = addAddress(token, "Work", "Second", "City", "GT", false);

    // Make second the default
    rest.exchange(
        baseUrl() + "/me/addresses/" + second.id() + "/default",
        HttpMethod.PATCH,
        withAuth(token),
        AddressResponse.class
    );

    // Fetch all addresses and verify only second is default
    ResponseEntity<List<AddressResponse>> list = rest.exchange(
        baseUrl() + "/me/addresses",
        HttpMethod.GET,
        withAuth(token),
        new ParameterizedTypeReference<>() {}
    );

    List<AddressResponse> addresses = list.getBody();
    assertThat(addresses).isNotNull();

    AddressResponse updatedFirst  = addresses.stream().filter(a -> a.id().equals(first.id())).findFirst().orElseThrow();
    AddressResponse updatedSecond = addresses.stream().filter(a -> a.id().equals(second.id())).findFirst().orElseThrow();

    assertThat(updatedFirst.isDefault()).isFalse();   // was default, now cleared
    assertThat(updatedSecond.isDefault()).isTrue();   // now the only default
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

  private AddressResponse addAddress(String authToken, String label, String street,
      String city, String country, boolean isDefault) {
    var request = new AddressRequest(label, street, city, null, null, country, isDefault);
    ResponseEntity<AddressResponse> response = rest.exchange(
        baseUrl() + "/me/addresses",
        HttpMethod.POST,
        withAuth(authToken, request),
        AddressResponse.class
    );
    assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CREATED);
    return response.getBody();
  }

  private HttpEntity<Void> withAuth(String authToken) {
    HttpHeaders headers = new HttpHeaders();
    headers.setBearerAuth(authToken);
    return new HttpEntity<>(headers);
  }

  private <T> HttpEntity<T> withAuth(String authToken, T body) {
    HttpHeaders headers = new HttpHeaders();
    headers.setBearerAuth(authToken);
    headers.setContentType(MediaType.APPLICATION_JSON);
    return new HttpEntity<>(body, headers);
  }

}
