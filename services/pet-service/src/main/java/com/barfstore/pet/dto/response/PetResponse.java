package com.barfstore.pet.dto.response;

import com.barfstore.pet.model.ActivityLevel;
import com.barfstore.pet.model.BreedSize;
import com.barfstore.pet.model.LifeStage;
import com.barfstore.pet.model.Species;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

public record PetResponse(

    Long id,
    Long customerId,
    String name,
    Species species,
    String breed,
    LocalDate birthdate,
    BigDecimal currentWeightKg,
    BigDecimal targetWeightKg,
    ActivityLevel activityLevel,
    Boolean sterilized,
    LifeStage lifeStage,
    BreedSize breedSize,
    String notes,
    LocalDateTime createdAt,
    LocalDateTime updatedAt

) {}
