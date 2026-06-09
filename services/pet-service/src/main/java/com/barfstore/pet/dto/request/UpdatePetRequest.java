package com.barfstore.pet.dto.request;

import com.barfstore.pet.model.ActivityLevel;
import com.barfstore.pet.model.BreedSize;
import com.barfstore.pet.model.LifeStage;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.LocalDate;

public record UpdatePetRequest(

    @Size(max = 100)
    String name,

    @Size(max = 100)
    String breed,

    LocalDate birthdate,

    @DecimalMin(value = "0.001")
    @Digits(integer = 3, fraction = 3)
    BigDecimal targetWeightKg,

    ActivityLevel activityLevel,

    Boolean sterilized,

    LifeStage lifeStage,

    BreedSize breedSize,

    @Size(max = 1000)
    String notes

) {}
