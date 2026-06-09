package com.barfstore.product.integration;

import static org.assertj.core.api.Assertions.assertThat;

import com.barfstore.product.BaseIntegrationTest;
import com.barfstore.product.dto.request.CategoryRequest;
import com.barfstore.product.dto.request.InventoryUpdateRequest;
import com.barfstore.product.dto.request.ProductRequest;
import com.barfstore.product.dto.response.AnimalTypeResponse;
import com.barfstore.product.dto.response.CategoryResponse;
import com.barfstore.product.dto.response.InventoryResponse;
import com.barfstore.product.dto.response.ProductResponse;
import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;

@DisplayName("Inventory — Integration Tests")
public class InventoryIntegrationTest extends BaseIntegrationTest {

  @Autowired private TestRestTemplate rest;
  @Autowired private JdbcTemplate jdbc;

  private ProductResponse product;

  @BeforeEach
  void setUp() {
    jdbc.execute("DELETE FROM inventory");
    jdbc.execute("DELETE FROM products");
    jdbc.execute("DELETE FROM categories");

    Long dogId = getAnimalTypeId("dog");
    CategoryResponse category =
        rest.postForEntity(
                baseUrl() + "/categories",
                new CategoryRequest("Proteins", dogId, null),
                CategoryResponse.class)
            .getBody();

    product =
        rest.postForEntity(
                baseUrl() + "/products",
                new ProductRequest(
                    "Chicken necks 500g", null, category.id(), new BigDecimal("4.99"), 500, null),
                ProductResponse.class)
            .getBody();
  }

  // ── GET /inventory/{productId} ────────────────────────────────────
  @Test
  @DisplayName("GET /inventory/{productId} → 200 returns inventory bootstrapped at zero")
  void findByProductId_returnsZeroOnCreation() {
    ResponseEntity<InventoryResponse> response =
        rest.getForEntity(baseUrl() + "/inventory/" + product.id(), InventoryResponse.class);

    assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);

    InventoryResponse body = response.getBody();
    assertThat(body).isNotNull();
    assertThat(body.productId()).isEqualTo(product.id());
    assertThat(body.quantity()).isZero();
    assertThat(body.reserved()).isZero();
    assertThat(body.available()).isZero();
  }

  @Test
  @DisplayName("GET /inventory/{productId} → 404 when product not found")
  void findByProductId_notFound() {
    ResponseEntity<String> response =
        rest.getForEntity(baseUrl() + "/inventory/9999", String.class);
    assertThat(response.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
  }

  // ── PATCH /inventory/{productId} ──────────────────────────────────
  @Test
  @DisplayName("PATCH /inventory/{productId} → adds stock with positive delta")
  void applyDelta_addStock_success() {
    applyDelta(product.id(), 10);

    ResponseEntity<InventoryResponse> response =
        rest.getForEntity(baseUrl() + "/inventory/" + product.id(), InventoryResponse.class);

    assertThat(response.getBody().quantity()).isEqualTo(10);
    assertThat(response.getBody().available()).isEqualTo(10);
  }

  @Test
  @DisplayName("PATCH /inventory/{productId} → subtracts stock with negative delta")
  void applyDelta_subtractStock_success() {
    applyDelta(product.id(), 10); // add 10 first
    applyDelta(product.id(), -3); // subtract 3

    ResponseEntity<InventoryResponse> response =
        rest.getForEntity(baseUrl() + "/inventory/" + product.id(), InventoryResponse.class);

    assertThat(response.getBody().quantity()).isEqualTo(7);
  }

  @Test
  @DisplayName("PATCH /inventory/{productId} → multiple deltas accumulate correctly")
  void applyDelta_multipleDeltas_accumulate() {
    applyDelta(product.id(), 20);
    applyDelta(product.id(), -5);
    applyDelta(product.id(), 3);
    applyDelta(product.id(), -8);

    ResponseEntity<InventoryResponse> response =
        rest.getForEntity(baseUrl() + "/inventory/" + product.id(), InventoryResponse.class);

    // 20 - 5 + 3 - 8 = 10
    assertThat(response.getBody().quantity()).isEqualTo(10);
  }

  @Test
  @DisplayName("PATCH /inventory/{productId} → 409 when stock would go negative")
  void applyDelta_insufficientStock_returns409() {
    applyDelta(product.id(), 5); // only 5 in stock

    // Try to subtract 10 — should fail
    ResponseEntity<String> response =
        rest.exchange(
            baseUrl() + "/inventory/" + product.id(),
            HttpMethod.PATCH,
            new HttpEntity<>(new InventoryUpdateRequest(-10)),
            String.class);

    assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);

    // Stock must remain unchanged
    ResponseEntity<InventoryResponse> check =
        rest.getForEntity(baseUrl() + "/inventory/" + product.id(), InventoryResponse.class);
    assertThat(check.getBody().quantity()).isEqualTo(5);
  }

  @Test
  @DisplayName("PATCH /inventory/{productId} → 409 when subtracting from zero stock")
  void applyDelta_subtractFromZero_returns409() {
    // No stock added — quantity is 0
    ResponseEntity<String> response =
        rest.exchange(
            baseUrl() + "/inventory/" + product.id(),
            HttpMethod.PATCH,
            new HttpEntity<>(new InventoryUpdateRequest(-1)),
            String.class);

    assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
  }

  // ── helpers ───────────────────────────────────────────────────────
  private void applyDelta(Long productId, int delta) {
    ResponseEntity<InventoryResponse> response =
        rest.exchange(
            baseUrl() + "/inventory/" + productId,
            HttpMethod.PATCH,
            new HttpEntity<>(new InventoryUpdateRequest(delta)),
            InventoryResponse.class);
    assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
  }

  private Long getAnimalTypeId(String slug) {
    return rest
        .exchange(
            baseUrl() + "/animal-types",
            HttpMethod.GET,
            null,
            new ParameterizedTypeReference<List<AnimalTypeResponse>>() {})
        .getBody()
        .stream()
        .filter(a -> a.slug().equals(slug))
        .findFirst()
        .orElseThrow()
        .id();
  }
}
