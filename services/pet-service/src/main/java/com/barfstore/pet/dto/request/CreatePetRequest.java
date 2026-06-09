package com.barfstore.pet.dto.request;

import com.barfstore.pet.model.ActivityLevel;
import com.barfstore.pet.model.BreedSize;
import com.barfstore.pet.model.LifeStage;
import com.barfstore.pet.model.Species;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.LocalDate;

public record CreatePetRequest(

    @NotBlank(message = "Name is required")
    @Size(max = 100, message = "Name must be at most 100 characters")
    String name,

    @NotNull(message = "Species is required")
    Species species,

    @Size(max = 100, message = "Breed must be at most 100 characters")
    String breed,

    LocalDate birthdate,

    @NotNull(message = "Current weight is required")
    @DecimalMin(value = "0.001", message = "Weight must be positive")
    @Digits(integer = 3, fraction = 3, message = "Weight format: max 3 integer + 3 decimal digits")
    BigDecimal currentWeightKg,

    @DecimalMin(value = "0.001", message = "Target weight must be positive")
    @Digits(integer = 3, fraction = 3)
    BigDecimal targetWeightKg,

    @NotNull(message = "Activity level is required")
    ActivityLevel activityLevel,

    @NotNull(message = "Sterilized flag is required")
    Boolean sterilized,

    @NotNull(message = "Life stage is required")
    LifeStage lifeStage,

    @NotNull(message = "Breed size is required")
    BreedSize breedSize,

    @Size(max = 1000, message = "Notes must be at most 1000 characters")
    String notes

) {}
