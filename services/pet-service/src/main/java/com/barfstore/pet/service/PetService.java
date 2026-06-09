package com.barfstore.pet.service;

import com.barfstore.common.dto.PageResponse;
import com.barfstore.pet.dto.request.AddWeightRequest;
import com.barfstore.pet.dto.request.CreatePetRequest;
import com.barfstore.pet.dto.request.UpdatePetRequest;
import com.barfstore.pet.dto.response.DietRecommendationResponse;
import com.barfstore.pet.dto.response.PetDetailResponse;
import com.barfstore.pet.dto.response.PetResponse;
import com.barfstore.pet.dto.response.WeightHistoryResponse;
import com.barfstore.pet.model.Species;
import java.time.LocalDate;
import java.util.List;
import org.springframework.data.domain.Pageable;

public interface PetService {

  // ── Pet CRUD ──────────────────────────────────────────────────────
  PetResponse createPet(Long customerId, CreatePetRequest request);
  PetDetailResponse getPetById(Long customerId, Long petId);
  PageResponse<PetResponse> getPetsByCustomer(Long customerId, Species species, Pageable pageable);
  PetResponse updatePet(Long customerId, Long petId, UpdatePetRequest request);
  void deletePet(Long customerId, Long petId);
  // ── Weight tracking ───────────────────────────────────────────────
  WeightHistoryResponse addWeightRecord(Long customerId, Long petId, AddWeightRequest request);
  PageResponse<WeightHistoryResponse> getWeightHistory(Long customerId, Long petId, Pageable pageable);
  List<WeightHistoryResponse> getWeightHistoryBetween(Long customerId, Long petId, LocalDate from, LocalDate to);
  // ── Diet calculator ───────────────────────────────────────────────
  DietRecommendationResponse calculateDiet(Long customerId, Long petId);
  // ── Admin ─────────────────────────────────────────────────────────
  PageResponse<PetResponse> getAllPets(Species species, Pageable pageable);

}
