package com.barfstore.product.integration;

import static org.assertj.core.api.Assertions.assertThat;

import com.barfstore.product.BaseIntegrationTest;
import com.barfstore.product.dto.response.AnimalTypeResponse;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

@DisplayName("AnimalType — Integration Tests")
class AnimalTypeIntegrationTest extends BaseIntegrationTest {

  @Autowired private TestRestTemplate rest;

  @Test
  @DisplayName("GET /animal-types → 200 returns seeded animal types")
  void findAll_returnsSeededAnimalTypes() {
    ResponseEntity<List<AnimalTypeResponse>> response =
        rest.exchange(
            baseUrl() + "/animal-types",
            HttpMethod.GET,
            null,
            new ParameterizedTypeReference<>() {});

    assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
    assertThat(response.getBody()).isNotNull();

    // Flyway V1 seeds 5 animal types — dog, cat, fish, lizard, bird
    assertThat(response.getBody()).hasSizeGreaterThanOrEqualTo(5);

    List<String> slugs = response.getBody().stream().map(AnimalTypeResponse::slug).toList();

    assertThat(slugs).contains("dog", "cat", "fish", "lizard", "bird");
  }

  @Test
  @DisplayName("GET /animal-types → public endpoint, no auth required")
  void findAll_isPublic_noAuthRequired() {
    // No Authorization header — should still return 200
    ResponseEntity<String> response = rest.getForEntity(baseUrl() + "/animal-types", String.class);

    assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
  }
}
