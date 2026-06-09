package com.barfstore.pet.integration;

import static org.assertj.core.api.Assertions.assertThat;

import com.barfstore.common.dto.PageResponse;
import com.barfstore.pet.BaseIntegrationTest;
import com.barfstore.pet.dto.request.AddWeightRequest;
import com.barfstore.pet.dto.request.CreatePetRequest;
import com.barfstore.pet.dto.request.UpdatePetRequest;
import com.barfstore.pet.dto.response.DietRecommendationResponse;
import com.barfstore.pet.dto.response.PetDetailResponse;
import com.barfstore.pet.dto.response.PetResponse;
import com.barfstore.pet.dto.response.WeightHistoryResponse;
import com.barfstore.pet.model.ActivityLevel;
import com.barfstore.pet.model.BreedSize;
import com.barfstore.pet.model.LifeStage;
import com.barfstore.pet.model.Species;
import java.math.BigDecimal;
import java.time.LocalDate;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

@DisplayName("Pet — Integration Tests")
class PetIntegrationTest extends BaseIntegrationTest {

  @BeforeEach
  void cleanUp() {
    jdbc.execute("DELETE FROM pet.weight_history");
    jdbc.execute("DELETE FROM pet.pets");
  }

  // ── Security ──────────────────────────────────────────────────────

  @Nested
  @DisplayName("Security")
  class SecurityTests {

    @Test
    @DisplayName("GET /api/v1/pets → 401 when no token provided")
    void getPets_unauthorized_whenNoToken() {
      ResponseEntity<String> response = rest.getForEntity(
          baseUrl() + "/api/v1/pets", String.class);
      assertThat(response.getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
    }

    @Test
    @DisplayName("POST /api/v1/pets → 401 when no token provided")
    void createPet_unauthorized_whenNoToken() {
      ResponseEntity<String> response = rest.postForEntity(
          baseUrl() + "/api/v1/pets", buildCreateRequest("Rex"), String.class);
      assertThat(response.getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
    }

    @Test
    @DisplayName("GET /api/v1/admin/pets → 403 when CUSTOMER tries admin endpoint")
    void adminPets_forbidden_forCustomer() {
      ResponseEntity<String> response = rest.exchange(
          baseUrl() + "/api/v1/admin/pets",
          HttpMethod.GET,
          customerRequest(),
          String.class);
      assertThat(response.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
    }

    @Test
    @DisplayName("GET /api/v1/admin/pets → 200 when ADMIN accesses admin endpoint")
    void adminPets_ok_forAdmin() {
      ResponseEntity<String> response = rest.exchange(
          baseUrl() + "/api/v1/admin/pets",
          HttpMethod.GET,
          adminRequest(),
          String.class);
      assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
    }

    @Test
    @DisplayName("GET /api/v1/pets/{id} → 404 when authenticated but pet belongs to other customer")
    void getPet_notFound_whenOtherCustomersPet() {
      // Create as TEST_CUSTOMER_ID (1L)
      PetResponse created = createPet("Rex");

      // Access with a different customer (different token, different X-User-Id)
      ResponseEntity<String> response = rest.exchange(
          baseUrl() + "/api/v1/pets/" + created.id(),
          HttpMethod.GET,
          new org.springframework.http.HttpEntity<>(buildHeaders(999L, ROLE_CUSTOMER)),
          String.class);

      // Ownership check — other customer cannot see this pet
      assertThat(response.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
    }
  }

  // ── POST /api/v1/pets ─────────────────────────────────────────────

  @Nested
  @DisplayName("POST /api/v1/pets")
  class CreatePetTests {

    @Test
    @DisplayName("201 creates pet and auto-records initial weight")
    void createPet_success_andRecordsInitialWeight() {
      ResponseEntity<PetResponse> response = rest.exchange(
          baseUrl() + "/api/v1/pets",
          HttpMethod.POST,
          customerRequest(buildCreateRequest("Rex")),
          PetResponse.class);

      assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CREATED);
      PetResponse body = response.getBody();
      assertThat(body).isNotNull();
      assertThat(body.id()).isNotNull();
      assertThat(body.name()).isEqualTo("Rex");
      assertThat(body.species()).isEqualTo(Species.DOG);
      assertThat(body.currentWeightKg()).isEqualByComparingTo("20.000");

      // Verify initial weight was auto-recorded
      ResponseEntity<PageResponse<WeightHistoryResponse>> history = rest.exchange(
          baseUrl() + "/api/v1/pets/" + body.id() + "/weight",
          HttpMethod.GET,
          customerRequest(),
          new ParameterizedTypeReference<>() {});
      assertThat(history.getBody().content()).hasSize(1);
      assertThat(history.getBody().content().get(0).weightKg())
          .isEqualByComparingTo("20.000");
    }

    @Test
    @DisplayName("400 when required fields missing")
    void createPet_badRequest_whenInvalid() {
      // name blank, weight null
      CreatePetRequest bad = new CreatePetRequest(
          "", Species.DOG, null, null, null, null,
          ActivityLevel.MODERATE, false, LifeStage.ADULT, BreedSize.MEDIUM, null);

      ResponseEntity<String> response = rest.exchange(
          baseUrl() + "/api/v1/pets",
          HttpMethod.POST,
          customerRequest(bad),
          String.class);

      assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
    }

    @Test
    @DisplayName("400 when weight is negative")
    void createPet_badRequest_whenNegativeWeight() {
      CreatePetRequest bad = new CreatePetRequest(
          "Rex", Species.DOG, null, null, BigDecimal.valueOf(-1),
          null, ActivityLevel.MODERATE, false, LifeStage.ADULT, BreedSize.MEDIUM, null);

      ResponseEntity<String> response = rest.exchange(
          baseUrl() + "/api/v1/pets",
          HttpMethod.POST,
          customerRequest(bad),
          String.class);

      assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
    }
  }

  // ── GET /api/v1/pets ──────────────────────────────────────────────

  @Nested
  @DisplayName("GET /api/v1/pets")
  class GetPetsTests {

    @Test
    @DisplayName("200 returns empty page when no pets exist")
    void getPets_emptyPage_whenNoneExist() {
      ResponseEntity<PageResponse<PetResponse>> response = rest.exchange(
          baseUrl() + "/api/v1/pets",
          HttpMethod.GET,
          customerRequest(),
          new ParameterizedTypeReference<>() {});

      assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
      assertThat(response.getBody().content()).isEmpty();
      assertThat(response.getBody().totalElements()).isZero();
    }

    @Test
    @DisplayName("200 returns only current customer's pets")
    void getPets_returnsOnlyOwnPets() {
      createPet("Rex");
      createPet("Luna");

      ResponseEntity<PageResponse<PetResponse>> response = rest.exchange(
          baseUrl() + "/api/v1/pets",
          HttpMethod.GET,
          customerRequest(),
          new ParameterizedTypeReference<>() {});

      assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
      assertThat(response.getBody().content()).hasSize(2);
    }

    @Test
    @DisplayName("200 filters by species")
    void getPets_filtersBySpecies() {
      createPet("Rex");   // DOG
      createPetCat("Michi");

      ResponseEntity<PageResponse<PetResponse>> response = rest.exchange(
          baseUrl() + "/api/v1/pets?species=DOG",
          HttpMethod.GET,
          customerRequest(),
          new ParameterizedTypeReference<>() {});

      assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
      assertThat(response.getBody().content()).hasSize(1);
      assertThat(response.getBody().content().get(0).name()).isEqualTo("Rex");
    }
  }

  // ── GET /api/v1/pets/{id} ─────────────────────────────────────────

  @Nested
  @DisplayName("GET /api/v1/pets/{id}")
  class GetPetByIdTests {

    @Test
    @DisplayName("200 returns pet detail with weight history")
    void getPet_success_withWeightHistory() {
      PetResponse created = createPet("Rex");

      ResponseEntity<PetDetailResponse> response = rest.exchange(
          baseUrl() + "/api/v1/pets/" + created.id(),
          HttpMethod.GET,
          customerRequest(),
          PetDetailResponse.class);

      assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
      assertThat(response.getBody().name()).isEqualTo("Rex");
      assertThat(response.getBody().weightHistory()).isNotEmpty();
    }

    @Test
    @DisplayName("404 when pet not found")
    void getPet_notFound() {
      ResponseEntity<String> response = rest.exchange(
          baseUrl() + "/api/v1/pets/9999",
          HttpMethod.GET,
          customerRequest(),
          String.class);
      assertThat(response.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
    }
  }

  // ── PUT /api/v1/pets/{id} ─────────────────────────────────────────

  @Nested
  @DisplayName("PUT /api/v1/pets/{id}")
  class UpdatePetTests {

    @Test
    @DisplayName("200 updates allowed fields")
    void updatePet_success() {
      PetResponse created = createPet("Rex");

      UpdatePetRequest update = new UpdatePetRequest(
          "Rex Updated", null, null,
          BigDecimal.valueOf(19.0), ActivityLevel.HIGH,
          true, LifeStage.ADULT, BreedSize.LARGE, "Lost some weight");

      ResponseEntity<PetResponse> response = rest.exchange(
          baseUrl() + "/api/v1/pets/" + created.id(),
          HttpMethod.PUT,
          customerRequest(update),
          PetResponse.class);

      assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
      assertThat(response.getBody().name()).isEqualTo("Rex Updated");
      assertThat(response.getBody().activityLevel()).isEqualTo(ActivityLevel.HIGH);
      assertThat(response.getBody().sterilized()).isTrue();
    }

    @Test
    @DisplayName("404 when updating another customer's pet")
    void updatePet_notFound_forOtherCustomer() {
      PetResponse created = createPet("Rex");

      UpdatePetRequest update = new UpdatePetRequest(
          "Hacked", null, null, null, null, null, null, null, null);

      ResponseEntity<String> response = rest.exchange(
          baseUrl() + "/api/v1/pets/" + created.id(),
          HttpMethod.PUT,
          new org.springframework.http.HttpEntity<>(update, buildHeaders(999L, ROLE_CUSTOMER)),
          String.class);

      assertThat(response.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
    }
  }

  // ── DELETE /api/v1/pets/{id} ──────────────────────────────────────

  @Nested
  @DisplayName("DELETE /api/v1/pets/{id}")
  class DeletePetTests {

    @Test
    @DisplayName("204 soft-deletes pet — no longer appears in listing")
    void deletePet_softDeletes_disappearsFromListing() {
      PetResponse created = createPet("Rex");

      ResponseEntity<Void> deleteResponse = rest.exchange(
          baseUrl() + "/api/v1/pets/" + created.id(),
          HttpMethod.DELETE,
          customerRequest(),
          Void.class);

      assertThat(deleteResponse.getStatusCode()).isEqualTo(HttpStatus.NO_CONTENT);

      ResponseEntity<PageResponse<PetResponse>> listing = rest.exchange(
          baseUrl() + "/api/v1/pets",
          HttpMethod.GET,
          customerRequest(),
          new ParameterizedTypeReference<>() {});

      assertThat(listing.getBody().content()).isEmpty();
    }

    @Test
    @DisplayName("404 when deleting another customer's pet")
    void deletePet_notFound_forOtherCustomer() {
      PetResponse created = createPet("Rex");

      ResponseEntity<String> response = rest.exchange(
          baseUrl() + "/api/v1/pets/" + created.id(),
          HttpMethod.DELETE,
          new org.springframework.http.HttpEntity<>(buildHeaders(999L, ROLE_CUSTOMER)),
          String.class);

      assertThat(response.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
    }
  }

  // ── Weight tracking ───────────────────────────────────────────────

  @Nested
  @DisplayName("Weight tracking")
  class WeightTrackingTests {

    @Test
    @DisplayName("POST /weight → 201 adds record and updates current weight on pet")
    void addWeight_success_updatesPetCurrentWeight() {
      PetResponse created = createPet("Rex");

      AddWeightRequest request = new AddWeightRequest(
          BigDecimal.valueOf(21.5), LocalDate.now(), "Monthly check");

      ResponseEntity<WeightHistoryResponse> response = rest.exchange(
          baseUrl() + "/api/v1/pets/" + created.id() + "/weight",
          HttpMethod.POST,
          customerRequest(request),
          WeightHistoryResponse.class);

      assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CREATED);
      assertThat(response.getBody().weightKg()).isEqualByComparingTo("21.5");

      // Verify current weight updated on pet
      ResponseEntity<PetDetailResponse> pet = rest.exchange(
          baseUrl() + "/api/v1/pets/" + created.id(),
          HttpMethod.GET,
          customerRequest(),
          PetDetailResponse.class);

      assertThat(pet.getBody().currentWeightKg()).isEqualByComparingTo("21.500");
    }

    @Test
    @DisplayName("GET /weight → 200 returns paginated history ordered by date desc")
    void getWeightHistory_returnsPaginatedDesc() {
      PetResponse created = createPet("Rex");

      // Add two more weight records (initial was auto-created on pet creation)
      rest.exchange(baseUrl() + "/api/v1/pets/" + created.id() + "/weight",
          HttpMethod.POST, customerRequest(new AddWeightRequest(
              BigDecimal.valueOf(20.5), LocalDate.now().minusDays(10), null)),
          WeightHistoryResponse.class);

      rest.exchange(baseUrl() + "/api/v1/pets/" + created.id() + "/weight",
          HttpMethod.POST, customerRequest(new AddWeightRequest(
              BigDecimal.valueOf(21.0), LocalDate.now(), null)),
          WeightHistoryResponse.class);

      ResponseEntity<PageResponse<WeightHistoryResponse>> response = rest.exchange(
          baseUrl() + "/api/v1/pets/" + created.id() + "/weight",
          HttpMethod.GET,
          customerRequest(),
          new ParameterizedTypeReference<>() {});

      assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
      assertThat(response.getBody().content()).hasSize(3); // initial + 2 added
      // Most recent first
      assertThat(response.getBody().content().get(0).weightKg())
          .isEqualByComparingTo("21.0");
    }

    @Test
    @DisplayName("GET /weight/range → 200 returns records within date range")
    void getWeightHistoryRange_filtersCorrectly() {
      PetResponse created = createPet("Rex");

      rest.exchange(baseUrl() + "/api/v1/pets/" + created.id() + "/weight",
          HttpMethod.POST, customerRequest(new AddWeightRequest(
              BigDecimal.valueOf(20.5), LocalDate.now().minusDays(20), null)),
          WeightHistoryResponse.class);

      rest.exchange(baseUrl() + "/api/v1/pets/" + created.id() + "/weight",
          HttpMethod.POST, customerRequest(new AddWeightRequest(
              BigDecimal.valueOf(21.0), LocalDate.now().minusDays(5), null)),
          WeightHistoryResponse.class);

      String from = LocalDate.now().minusDays(10).toString();
      String to   = LocalDate.now().toString();

      ResponseEntity<WeightHistoryResponse[]> response = rest.exchange(
          baseUrl() + "/api/v1/pets/" + created.id() + "/weight/range"
              + "?from=" + from + "&to=" + to,
          HttpMethod.GET,
          customerRequest(),
          WeightHistoryResponse[].class);

      assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
      assertThat(response.getBody()).hasSize(1);
      assertThat(response.getBody()[0].weightKg()).isEqualByComparingTo("21.0");
    }
  }

  // ── Diet calculator ───────────────────────────────────────────────

  @Nested
  @DisplayName("GET /api/v1/pets/{id}/diet")
  class DietCalculatorTests {

    @Test
    @DisplayName("200 returns diet recommendation for a dog")
    void calculateDiet_dog_success() {
      PetResponse created = createPet("Rex");

      ResponseEntity<DietRecommendationResponse> response = rest.exchange(
          baseUrl() + "/api/v1/pets/" + created.id() + "/diet",
          HttpMethod.GET,
          customerRequest(),
          DietRecommendationResponse.class);

      assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
      DietRecommendationResponse body = response.getBody();
      assertThat(body).isNotNull();
      assertThat(body.species()).isEqualTo(Species.DOG);
      assertThat(body.dailyAmountGrams()).isGreaterThan(0);
      assertThat(body.mealPlan()).isNotEmpty();
      assertThat(body.adjustedPercentage()).isGreaterThanOrEqualTo(1.0);
    }

    @Test
    @DisplayName("200 returns diet recommendation for a cat")
    void calculateDiet_cat_success() {
      PetResponse created = createPetCat("Michi");

      ResponseEntity<DietRecommendationResponse> response = rest.exchange(
          baseUrl() + "/api/v1/pets/" + created.id() + "/diet",
          HttpMethod.GET,
          customerRequest(),
          DietRecommendationResponse.class);

      assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
      assertThat(response.getBody().species()).isEqualTo(Species.CAT);
      assertThat(response.getBody().dailyAmountGrams()).isGreaterThan(0);
    }

    @Test
    @DisplayName("200 uses target weight as reference when set")
    void calculateDiet_usesTargetWeight_whenSet() {
      // Create pet with target weight lower than current
      CreatePetRequest request = new CreatePetRequest(
          "Gordo", Species.DOG, "Labrador",
          LocalDate.of(2020, 1, 1),
          BigDecimal.valueOf(30.0),   // current (overweight)
          BigDecimal.valueOf(25.0),   // target
          ActivityLevel.LOW, true, LifeStage.ADULT, BreedSize.LARGE, null);

      ResponseEntity<PetResponse> created = rest.exchange(
          baseUrl() + "/api/v1/pets",
          HttpMethod.POST,
          customerRequest(request),
          PetResponse.class);

      ResponseEntity<DietRecommendationResponse> diet = rest.exchange(
          baseUrl() + "/api/v1/pets/" + created.getBody().id() + "/diet",
          HttpMethod.GET,
          customerRequest(),
          DietRecommendationResponse.class);

      assertThat(diet.getBody().referenceWeightKg())
          .isEqualByComparingTo("25.0"); // target, not current
    }
  }

  // ── Helpers ───────────────────────────────────────────────────────

  private PetResponse createPet(String name) {
    ResponseEntity<PetResponse> response = rest.exchange(
        baseUrl() + "/api/v1/pets",
        HttpMethod.POST,
        customerRequest(buildCreateRequest(name)),
        PetResponse.class);
    assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CREATED);
    return response.getBody();
  }

  private PetResponse createPetCat(String name) {
    CreatePetRequest request = new CreatePetRequest(
        name, Species.CAT, "Siamese",
        LocalDate.of(2021, 6, 1),
        BigDecimal.valueOf(4.5), null,
        ActivityLevel.MODERATE, false,
        LifeStage.ADULT, BreedSize.NOT_APPLICABLE, null);

    ResponseEntity<PetResponse> response = rest.exchange(
        baseUrl() + "/api/v1/pets",
        HttpMethod.POST,
        customerRequest(request),
        PetResponse.class);
    assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CREATED);
    return response.getBody();
  }

  private CreatePetRequest buildCreateRequest(String name) {
    return new CreatePetRequest(
        name, Species.DOG, "Labrador",
        LocalDate.of(2020, 3, 15),
        BigDecimal.valueOf(20.0), null,
        ActivityLevel.MODERATE, false,
        LifeStage.ADULT, BreedSize.LARGE, null);
  }

  private org.springframework.http.HttpHeaders buildHeaders(Long userId, String role) {
    org.springframework.http.HttpHeaders headers = new org.springframework.http.HttpHeaders();
    headers.setBearerAuth(generateToken(userId, role));
    headers.set("X-User-Id",    userId.toString());
    headers.set("X-User-Role",  role);
    headers.set("Content-Type", "application/json");
    return headers;
  }
}
