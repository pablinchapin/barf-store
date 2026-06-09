package com.barfstore.pet.service.impl;

import com.barfstore.common.dto.PageResponse;
import com.barfstore.common.exception.ResourceNotFoundException;
import com.barfstore.pet.dto.request.AddWeightRequest;
import com.barfstore.pet.dto.request.CreatePetRequest;
import com.barfstore.pet.dto.request.UpdatePetRequest;
import com.barfstore.pet.dto.response.DietRecommendationResponse;
import com.barfstore.pet.dto.response.PetDetailResponse;
import com.barfstore.pet.dto.response.PetResponse;
import com.barfstore.pet.dto.response.WeightHistoryResponse;
import com.barfstore.pet.model.Pet;
import com.barfstore.pet.model.Species;
import com.barfstore.pet.model.WeightHistory;
import com.barfstore.pet.repository.PetRepository;
import com.barfstore.pet.repository.WeightHistoryRepository;
import com.barfstore.pet.service.PetService;
import com.barfstore.pet.service.calculator.BarfCalculatorRegistry;
import java.time.LocalDate;
import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@RequiredArgsConstructor
public class PetServiceImpl implements PetService {

  private final PetRepository petRepository;
  private final WeightHistoryRepository weightHistoryRepository;
  private final PetMapper petMapper;
  private final BarfCalculatorRegistry calculatorRegistry;

  // ── Pet CRUD ──────────────────────────────────────────────────────

  @Override
  @Transactional
  public PetResponse createPet(Long customerId, CreatePetRequest request) {
    Pet pet = petMapper.toEntity(request);
    pet.setCustomerId(customerId);

    Pet saved = petRepository.save(pet);

    // Record the initial weight in history
    WeightHistory initialWeight = WeightHistory.builder()
        .weightKg(saved.getCurrentWeightKg())
        .measuredAt(LocalDate.now())
        .notes("Initial weight at registration")
        .build();
    saved.addWeightRecord(initialWeight);
    petRepository.save(saved);

    log.info("Pet created — id: {} name: {} customerId: {}", saved.getId(), saved.getName(), customerId);
    return petMapper.toResponse(saved);
  }

  @Override
  @Transactional(readOnly = true)
  public PetDetailResponse getPetById(Long customerId, Long petId) {
    Pet pet = findPetOwnedBy(customerId, petId);
    return petMapper.toDetailResponse(pet);
  }

  @Override
  @Transactional(readOnly = true)
  public PageResponse<PetResponse> getPetsByCustomer(Long customerId, Species species, Pageable pageable) {
    var page = species != null
        ? petRepository.findByCustomerIdAndSpecies(customerId, species, pageable)
        : petRepository.findByCustomerId(customerId, pageable);

    return PageResponse.from(page, petMapper::toResponse);
  }

  @Override
  @Transactional
  public PetResponse updatePet(Long customerId, Long petId, UpdatePetRequest request) {
    Pet pet = findPetOwnedBy(customerId, petId);
    petMapper.updateEntity(request, pet);
    Pet saved = petRepository.save(pet);
    log.info("Pet updated — id: {} customerId: {}", petId, customerId);
    return petMapper.toResponse(saved);
  }

  @Override
  @Transactional
  public void deletePet(Long customerId, Long petId) {
    Pet pet = findPetOwnedBy(customerId, petId);
    pet.softDelete();
    petRepository.save(pet);
    log.info("Pet soft-deleted — id: {} customerId: {}", petId, customerId);
  }

  // ── Weight tracking ───────────────────────────────────────────────

  @Override
  @Transactional
  public WeightHistoryResponse addWeightRecord(Long customerId, Long petId, AddWeightRequest request) {
    Pet pet = findPetOwnedBy(customerId, petId);

    WeightHistory record = WeightHistory.builder()
        .weightKg(request.weightKg())
        .measuredAt(request.measuredAt() != null ? request.measuredAt() : LocalDate.now())
        .notes(request.notes())
        .build();

    pet.addWeightRecord(record);
    petRepository.save(pet);

    log.info("Weight recorded — petId: {} weight: {}kg", petId, request.weightKg());
    return petMapper.toWeightHistoryResponse(record);
  }

  @Override
  @Transactional(readOnly = true)
  public PageResponse<WeightHistoryResponse> getWeightHistory(Long customerId, Long petId, Pageable pageable) {
    findPetOwnedBy(customerId, petId); // ownership check
    var page = weightHistoryRepository.findByPetIdOrderByMeasuredAtDesc(petId, pageable);
    return PageResponse.from(page, petMapper::toWeightHistoryResponse);
  }

  @Override
  @Transactional(readOnly = true)
  public List<WeightHistoryResponse> getWeightHistoryBetween(
      Long customerId, Long petId, LocalDate from, LocalDate to) {
    findPetOwnedBy(customerId, petId); // ownership check
    return weightHistoryRepository
        .findByPetIdAndMeasuredAtBetweenOrderByMeasuredAtAsc(petId, from, to)
        .stream()
        .map(petMapper::toWeightHistoryResponse)
        .toList();
  }

  // ── Diet calculator ───────────────────────────────────────────────

  @Override
  @Transactional(readOnly = true)
  public DietRecommendationResponse calculateDiet(Long customerId, Long petId) {
    Pet pet = findPetOwnedBy(customerId, petId);
    DietRecommendationResponse recommendation = calculatorRegistry
        .forSpecies(pet.getSpecies())
        .calculate(pet);
    log.info("Diet calculated — petId: {} species: {} dailyGrams: {}",
        petId, pet.getSpecies(), recommendation.dailyAmountGrams());
    return recommendation;
  }

  // ── Admin ─────────────────────────────────────────────────────────

  @Override
  @Transactional(readOnly = true)
  public PageResponse<PetResponse> getAllPets(Species species, Pageable pageable) {
    var page = species != null
        ? petRepository.findBySpecies(species, pageable)
        : petRepository.findAll(pageable);
    return PageResponse.from(page, petMapper::toResponse);
  }

  // ── Helpers ───────────────────────────────────────────────────────

  private Pet findPetOwnedBy(Long customerId, Long petId) {
    return petRepository.findByIdAndCustomerId(petId, customerId)
        .orElseThrow(() -> new ResourceNotFoundException("Pet", petId));
  }
}