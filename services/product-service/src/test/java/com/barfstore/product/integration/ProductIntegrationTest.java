package com.barfstore.product.integration;

import static org.assertj.core.api.Assertions.assertThat;

import com.barfstore.common.dto.PageResponse;
import com.barfstore.product.BaseIntegrationTest;
import com.barfstore.product.dto.request.CategoryRequest;
import com.barfstore.product.dto.request.ProductRequest;
import com.barfstore.product.dto.response.AnimalTypeResponse;
import com.barfstore.product.dto.response.CategoryResponse;
import com.barfstore.product.dto.response.ProductResponse;
import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;

@DisplayName("Product — Integration Tests")
public class ProductIntegrationTest extends BaseIntegrationTest {

  @Autowired private TestRestTemplate rest;
  @Autowired private JdbcTemplate jdbc;

  private Long categoryId;

  @BeforeEach
  void setUp() {
    jdbc.execute("DELETE FROM inventory");
    jdbc.execute("DELETE FROM products");
    jdbc.execute("DELETE FROM categories");

    // Create a category to attach products to
    Long dogId = getAnimalTypeId("dog");
    CategoryResponse category =
        rest.postForEntity(
                baseUrl() + "/categories",
                new CategoryRequest("Proteins", dogId, null),
                CategoryResponse.class)
            .getBody();

    assertThat(category).isNotNull();
    categoryId = category.id();
  }

  // ── GET /products ─────────────────────────────────────────────────
  @Test
  @DisplayName("GET /products → 200 returns empty page when no products exist")
  void findAll_emptyWhenNoneExist() {
    ResponseEntity<PageResponse<ProductResponse>> response =
        rest.exchange(
            baseUrl() + "/products", HttpMethod.GET, null, new ParameterizedTypeReference<>() {});

    assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
    assertThat(response.getBody()).isNotNull();
    assertThat(response.getBody().content()).isEmpty();
    assertThat(response.getBody().totalElements()).isZero();
  }

  @Test
  @DisplayName("GET /products → public endpoint, no auth required")
  void findAll_isPublic() {
    ResponseEntity<String> response = rest.getForEntity(baseUrl() + "/products", String.class);
    assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
  }

  @Test
  @DisplayName("GET /products?categoryId → filters by category")
  void findAll_filtersByCategoryId() {
    createProduct("Chicken necks 500g", categoryId);
    createProduct("Beef liver 500g", categoryId);

    ResponseEntity<PageResponse<ProductResponse>> response =
        rest.exchange(
            baseUrl() + "/products?categoryId=" + categoryId,
            HttpMethod.GET,
            null,
            new ParameterizedTypeReference<>() {});

    assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
    assertThat(response.getBody().content()).hasSize(2);
  }

  @Test
  @DisplayName("GET /products?animalTypeSlug=dog → filters by animal type")
  void findAll_filtersByAnimalTypeSlug() {
    createProduct("Chicken necks 500g", categoryId);

    ResponseEntity<PageResponse<ProductResponse>> response =
        rest.exchange(
            baseUrl() + "/products?animalTypeSlug=dog",
            HttpMethod.GET,
            null,
            new ParameterizedTypeReference<>() {});

    assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
    assertThat(response.getBody().content()).hasSize(1);
    assertThat(response.getBody().content().get(0).category().animalType().slug()).isEqualTo("dog");
  }

  // ── GET /products/{id} ────────────────────────────────────────────
  @Test
  @DisplayName("GET /products/{id} → 200 returns product")
  void findById_success() {
    ProductResponse created = createProduct("Chicken necks 500g", categoryId);

    ResponseEntity<ProductResponse> response =
        rest.getForEntity(baseUrl() + "/products/" + created.id(), ProductResponse.class);

    assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
    assertThat(response.getBody().name()).isEqualTo("Chicken necks 500g");
  }

  @Test
  @DisplayName("GET /products/{id} → 404 when not found")
  void findById_notFound() {
    ResponseEntity<String> response = rest.getForEntity(baseUrl() + "/products/9999", String.class);
    assertThat(response.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
  }

  // ── GET /products/slug/{slug} ─────────────────────────────────────
  @Test
  @DisplayName("GET /products/slug/{slug} → 200 returns product by slug")
  void findBySlug_success() {
    createProduct("Chicken necks 500g", categoryId);

    ResponseEntity<ProductResponse> response =
        rest.getForEntity(baseUrl() + "/products/slug/chicken-necks-500g", ProductResponse.class);

    assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
    assertThat(response.getBody().slug()).isEqualTo("chicken-necks-500g");
  }

  // ── POST /products ────────────────────────────────────────────────
  @Test
  @DisplayName("POST /products → 201 creates product and bootstraps inventory")
  void create_success_andBootstrapsInventory() {
    var request =
        new ProductRequest(
            "Beef heart 500g", "Fresh beef heart", categoryId, new BigDecimal("6.99"), 500, null);

    ResponseEntity<ProductResponse> response =
        rest.postForEntity(baseUrl() + "/products", request, ProductResponse.class);

    assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CREATED);

    ProductResponse body = response.getBody();
    assertThat(body).isNotNull();
    assertThat(body.id()).isNotNull();
    assertThat(body.name()).isEqualTo("Beef heart 500g");
    assertThat(body.slug()).isEqualTo("beef-heart-500g");
    assertThat(body.price()).isEqualByComparingTo("6.99");

    // Verify inventory was bootstrapped by checking it via inventory endpoint
    ResponseEntity<String> invResponse =
        rest.getForEntity(baseUrl() + "/inventory/" + body.id(), String.class);
    assertThat(invResponse.getStatusCode()).isEqualTo(HttpStatus.OK);
  }

  @Test
  @DisplayName("POST /products → 409 when slug already exists")
  void create_conflict_whenSlugExists() {
    createProduct("Chicken necks 500g", categoryId);

    var request =
        new ProductRequest(
            "Chicken necks 500g", null, categoryId, new BigDecimal("4.99"), 500, null);
    ResponseEntity<String> response =
        rest.postForEntity(baseUrl() + "/products", request, String.class);

    assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
  }

  @Test
  @DisplayName("POST /products → 400 when required fields missing")
  void create_badRequest_whenInvalid() {
    // Missing name, price = 0 (not positive)
    var request = new ProductRequest("", null, categoryId, BigDecimal.ZERO, 500, null);
    ResponseEntity<String> response =
        rest.postForEntity(baseUrl() + "/products", request, String.class);

    assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
  }

  // ── DELETE /products/{id} ─────────────────────────────────────────
  @Test
  @DisplayName("DELETE /products/{id} → 204 deactivates product (soft delete)")
  void deactivate_success() {
    ProductResponse created = createProduct("Chicken necks 500g", categoryId);

    ResponseEntity<Void> deleteResponse =
        rest.exchange(baseUrl() + "/products/" + created.id(), HttpMethod.DELETE, null, Void.class);

    assertThat(deleteResponse.getStatusCode()).isEqualTo(HttpStatus.NO_CONTENT);

    // Product should no longer appear in active listing
    ResponseEntity<PageResponse<ProductResponse>> listing =
        rest.exchange(
            baseUrl() + "/products", HttpMethod.GET, null, new ParameterizedTypeReference<>() {});
    assertThat(listing.getBody().content()).isEmpty();
  }

  // ── helpers ───────────────────────────────────────────────────────
  private ProductResponse createProduct(String name, Long catId) {
    var request = new ProductRequest(name, null, catId, new BigDecimal("4.99"), 500, null);
    ResponseEntity<ProductResponse> response =
        rest.postForEntity(baseUrl() + "/products", request, ProductResponse.class);
    assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CREATED);
    return response.getBody();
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
