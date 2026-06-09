package com.barfstore.pet.dto.response;

import com.barfstore.pet.dto.MealPlanItem;
import com.barfstore.pet.model.ActivityLevel;
import com.barfstore.pet.model.BreedSize;
import com.barfstore.pet.model.LifeStage;
import com.barfstore.pet.model.Species;
import java.math.BigDecimal;
import java.util.List;

public record DietRecommendationResponse(

    Long petId,
    String petName,
    Species species,
    LifeStage lifeStage,
    BreedSize breedSize,
    ActivityLevel activityLevel,
    Boolean sterilized,
    BigDecimal currentWeightKg,
    BigDecimal referenceWeightKg,
    double basePercentage,
    double adjustedPercentage,
    double dailyAmountGrams,
    String rationale,
    List<MealPlanItem> mealPlan

) {}
