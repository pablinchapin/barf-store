package com.barfstore.pet.controller;

import com.barfstore.common.dto.PageResponse;
import com.barfstore.pet.dto.request.AddWeightRequest;
import com.barfstore.pet.dto.request.CreatePetRequest;
import com.barfstore.pet.dto.request.UpdatePetRequest;
import com.barfstore.pet.dto.response.DietRecommendationResponse;
import com.barfstore.pet.dto.response.PetDetailResponse;
import com.barfstore.pet.dto.response.PetResponse;
import com.barfstore.pet.dto.response.WeightHistoryResponse;
import com.barfstore.pet.model.Species;
import com.barfstore.pet.service.PetService;
import jakarta.validation.Valid;
import java.time.LocalDate;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/pets")
@RequiredArgsConstructor
public class PetController {

  private final PetService petService;

  // ── Customer: Pet CRUD ────────────────────────────────────────────

  @PostMapping
  @PreAuthorize("hasRole('CUSTOMER') or hasRole('ADMIN')")
  public ResponseEntity<PetResponse> createPet(
      @RequestHeader("X-User-Id") Long customerId,
      @Valid @RequestBody CreatePetRequest request) {
    return ResponseEntity.status(HttpStatus.CREATED)
        .body(petService.createPet(customerId, request));
  }

  @GetMapping
  @PreAuthorize("hasRole('CUSTOMER') or hasRole('ADMIN')")
  public ResponseEntity<PageResponse<PetResponse>> getMyPets(
      @RequestHeader("X-User-Id") Long customerId,
      @RequestParam(required = false) Species species,
      @RequestParam(defaultValue = "0")  int page,
      @RequestParam(defaultValue = "10") int size) {
    PageRequest pageable = PageRequest.of(page, size, Sort.by("name").ascending());
    return ResponseEntity.ok(petService.getPetsByCustomer(customerId, species, pageable));
  }

  @GetMapping("/{petId}")
  @PreAuthorize("hasRole('CUSTOMER') or hasRole('ADMIN')")
  public ResponseEntity<PetDetailResponse> getPet(
      @RequestHeader("X-User-Id") Long customerId,
      @PathVariable Long petId) {
    return ResponseEntity.ok(petService.getPetById(customerId, petId));
  }

  @PutMapping("/{petId}")
  @PreAuthorize("hasRole('CUSTOMER') or hasRole('ADMIN')")
  public ResponseEntity<PetResponse> updatePet(
      @RequestHeader("X-User-Id") Long customerId,
      @PathVariable Long petId,
      @Valid @RequestBody UpdatePetRequest request) {
    return ResponseEntity.ok(petService.updatePet(customerId, petId, request));
  }

  @DeleteMapping("/{petId}")
  @PreAuthorize("hasRole('CUSTOMER') or hasRole('ADMIN')")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  public void deletePet(
      @RequestHeader("X-User-Id") Long customerId,
      @PathVariable Long petId) {
    petService.deletePet(customerId, petId);
  }

  // ── Customer: Weight tracking ─────────────────────────────────────

  @PostMapping("/{petId}/weight")
  @PreAuthorize("hasRole('CUSTOMER') or hasRole('ADMIN')")
  public ResponseEntity<WeightHistoryResponse> addWeight(
      @RequestHeader("X-User-Id") Long customerId,
      @PathVariable Long petId,
      @Valid @RequestBody AddWeightRequest request) {
    return ResponseEntity.status(HttpStatus.CREATED)
        .body(petService.addWeightRecord(customerId, petId, request));
  }

  @GetMapping("/{petId}/weight")
  @PreAuthorize("hasRole('CUSTOMER') or hasRole('ADMIN')")
  public ResponseEntity<PageResponse<WeightHistoryResponse>> getWeightHistory(
      @RequestHeader("X-User-Id") Long customerId,
      @PathVariable Long petId,
      @RequestParam(defaultValue = "0")  int page,
      @RequestParam(defaultValue = "20") int size) {
    PageRequest pageable = PageRequest.of(page, size);
    return ResponseEntity.ok(petService.getWeightHistory(customerId, petId, pageable));
  }

  @GetMapping("/{petId}/weight/range")
  @PreAuthorize("hasRole('CUSTOMER') or hasRole('ADMIN')")
  public ResponseEntity<List<WeightHistoryResponse>> getWeightHistoryRange(
      @RequestHeader("X-User-Id") Long customerId,
      @PathVariable Long petId,
      @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
      @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
    return ResponseEntity.ok(petService.getWeightHistoryBetween(customerId, petId, from, to));
  }

  // ── Customer: Diet calculator ─────────────────────────────────────

  @GetMapping("/{petId}/diet")
  @PreAuthorize("hasRole('CUSTOMER') or hasRole('ADMIN')")
  public ResponseEntity<DietRecommendationResponse> getDietRecommendation(
      @RequestHeader("X-User-Id") Long customerId,
      @PathVariable Long petId) {
    return ResponseEntity.ok(petService.calculateDiet(customerId, petId));
  }

  // ── Admin ─────────────────────────────────────────────────────────

  @GetMapping("/admin/pets")
  @PreAuthorize("hasRole('ADMIN')")
  public ResponseEntity<PageResponse<PetResponse>> getAllPets(
      @RequestParam(required = false) Species species,
      @RequestParam(defaultValue = "0")  int page,
      @RequestParam(defaultValue = "20") int size) {
    PageRequest pageable = PageRequest.of(page, size, Sort.by("createdAt").descending());
    return ResponseEntity.ok(petService.getAllPets(species, pageable));
  }
}