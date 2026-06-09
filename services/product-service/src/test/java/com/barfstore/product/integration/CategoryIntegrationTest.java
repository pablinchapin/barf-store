package com.barfstore.product.integration;

import static org.assertj.core.api.Assertions.assertThat;

import com.barfstore.product.BaseIntegrationTest;
import com.barfstore.product.dto.request.CategoryRequest;
import com.barfstore.product.dto.response.AnimalTypeResponse;
import com.barfstore.product.dto.response.CategoryResponse;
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

@DisplayName("Category — Integration Tests")
public class CategoryIntegrationTest extends BaseIntegrationTest {

  @Autowired private TestRestTemplate rest;
  @Autowired private JdbcTemplate jdbc;

  @BeforeEach
  void cleanCategories() {
    // Only clean categories — animal_types are seeded by Flyway and must remain
    jdbc.execute("DELETE FROM categories");
  }

  // ── GET /categories ───────────────────────────────────────────────
  @Test
  @DisplayName("GET /categories → 200 returns empty list when no categories exist")
  void findAll_emptyWhenNoneExist() {
    ResponseEntity<List<CategoryResponse>> response =
        rest.exchange(
            baseUrl() + "/categories", HttpMethod.GET, null, new ParameterizedTypeReference<>() {});

    assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
    assertThat(response.getBody()).isEmpty();
  }

  @Test
  @DisplayName("GET /categories?animalTypeSlug=dog → filters by animal type")
  void findAll_filterByAnimalTypeSlug() {
    Long dogId = getAnimalTypeId("dog");
    Long catId = getAnimalTypeId("cat");

    createCategory("Dog Proteins", dogId);
    createCategory("Cat Proteins", catId);

    ResponseEntity<List<CategoryResponse>> response =
        rest.exchange(
            baseUrl() + "/categories?animalTypeSlug=dog",
            HttpMethod.GET,
            null,
            new ParameterizedTypeReference<>() {});

    assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
    assertThat(response.getBody()).hasSize(1);
    assertThat(response.getBody().get(0).name()).isEqualTo("Dog Proteins");
    assertThat(response.getBody().get(0).animalType().slug()).isEqualTo("dog");
  }

  // ── POST /categories ──────────────────────────────────────────────

  @Test
  @DisplayName("POST /categories → 201 creates category")
  void create_success() {
    Long dogId = getAnimalTypeId("dog");
    var request = new CategoryRequest("Raw Meaty Bones", dogId, "Bones for dogs");

    ResponseEntity<CategoryResponse> response =
        rest.postForEntity(baseUrl() + "/categories", request, CategoryResponse.class);

    assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CREATED);

    CategoryResponse body = response.getBody();
    assertThat(body).isNotNull();
    assertThat(body.id()).isNotNull();
    assertThat(body.name()).isEqualTo("Raw Meaty Bones");
    assertThat(body.slug()).isEqualTo("raw-meaty-bones");
    assertThat(body.animalType().slug()).isEqualTo("dog");
  }

  @Test
  @DisplayName("POST /categories → 409 when slug already exists")
  void create_conflict_whenSlugExists() {
    Long dogId = getAnimalTypeId("dog");

    createCategory("Proteins", dogId);

    // Second category with same name → same slug → conflict
    var request = new CategoryRequest("Proteins", dogId, null);
    ResponseEntity<String> response =
        rest.postForEntity(baseUrl() + "/categories", request, String.class);

    assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
  }

  @Test
  @DisplayName("POST /categories → 400 when required fields missing")
  void create_badRequest_whenNameMissing() {
    var request = new CategoryRequest("", 1L, null);
    ResponseEntity<String> response =
        rest.postForEntity(baseUrl() + "/categories", request, String.class);

    assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
  }

  // ── helpers ───────────────────────────────────────────────────────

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

  private void createCategory(String name, Long animalTypeId) {
    rest.postForEntity(
        baseUrl() + "/categories",
        new CategoryRequest(name, animalTypeId, null),
        CategoryResponse.class);
  }
}
