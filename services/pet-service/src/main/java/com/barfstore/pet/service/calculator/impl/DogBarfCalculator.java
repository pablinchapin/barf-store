package com.barfstore.pet.service.calculator.impl;

import com.barfstore.pet.dto.MealPlanItem;
import com.barfstore.pet.dto.response.DietRecommendationResponse;
import com.barfstore.pet.model.BreedSize;
import com.barfstore.pet.model.LifeStage;
import com.barfstore.pet.model.Pet;
import com.barfstore.pet.model.Species;
import com.barfstore.pet.service.calculator.BarfCalculator;
import java.math.BigDecimal;
import java.util.List;
import org.springframework.stereotype.Component;

/**
 * BARF calculator for dogs.
 *
 * Base % of body weight per day by life stage:
 *   PUPPY  → 8–10 % (using 9% midpoint)
 *   ADULT  → 2–3 % (2.5% baseline)
 *   SENIOR → 1.5–2 % (1.8% baseline)
 *
 * Activity multipliers applied to adult/senior base:
 *   SEDENTARY  → 0.80
 *   LOW        → 0.90
 *   MODERATE   → 1.00
 *   HIGH       → 1.15
 *   VERY_HIGH  → 1.30
 *
 * Breed-size adjustment (adult only — larger breeds metabolise slower):
 *   TOY    → +0.20 % (higher metabolism)
 *   SMALL  → +0.10 %
 *   MEDIUM → baseline
 *   LARGE  → −0.10 %
 *   GIANT  → −0.20 %
 *
 * Sterilised adjustment: −0.20 % (reduced caloric need)
 *
 * Meal composition (adult dog — approximate raw-fed guidelines):
 *   Muscle meat    60 %
 *   Raw meaty bone 15 %
 *   Organ          10 % (5 % liver, 5 % other secreting organs)
 *   Vegetables     10 %
 *   Eggs / dairy    3 %
 *   Seeds / fruit   2 %
 */
@Component
public class DogBarfCalculator implements BarfCalculator {

  @Override
  public boolean supports(Species species) {
    return Species.DOG == species;
  }

  @Override
  public DietRecommendationResponse calculate(Pet pet) {

    BigDecimal referenceWeight = pet.getTargetWeightKg() != null
        ? pet.getTargetWeightKg()
        : pet.getCurrentWeightKg();

    double refKg = referenceWeight.doubleValue();

    double basePercentage = switch (pet.getLifeStage()) {
      case PUPPY    -> 9.0;
      case JUVENILE -> 5.0;
      case ADULT    -> 2.5;
      case SENIOR   -> 1.8;
      default       -> 2.5;  // KITTEN shouldn't reach here
    };

    double adjusted = basePercentage;

    // Activity modifier (not applied to puppies — they need the full amount)
    if (pet.getLifeStage() != LifeStage.PUPPY && pet.getLifeStage() != LifeStage.JUVENILE) {
      double activityMultiplier = switch (pet.getActivityLevel()) {
        case SEDENTARY -> 0.80;
        case LOW       -> 0.90;
        case MODERATE  -> 1.00;
        case HIGH      -> 1.15;
        case VERY_HIGH -> 1.30;
      };
      adjusted *= activityMultiplier;

      // Breed-size adjustment (adult/senior only)
      double breedAdj = switch (pet.getBreedSize()) {
        case TOY            ->  0.20;
        case SMALL          ->  0.10;
        case MEDIUM         ->  0.00;
        case LARGE          -> -0.10;
        case GIANT          -> -0.20;
        case NOT_APPLICABLE ->  0.00;
      };
      adjusted += breedAdj;

      // Sterilised adjustment
      if (Boolean.TRUE.equals(pet.getSterilized())) {
        adjusted -= 0.20;
      }
    }

    // Safety floor
    adjusted = Math.max(adjusted, 1.0);

    double dailyGrams = (adjusted / 100.0) * refKg * 1000.0;

    List<MealPlanItem> mealPlan = buildMealPlan(dailyGrams, pet.getLifeStage());

    String rationale = buildRationale(pet, basePercentage, adjusted);

    return new DietRecommendationResponse(
        pet.getId(),
        pet.getName(),
        pet.getSpecies(),
        pet.getLifeStage(),
        pet.getBreedSize(),
        pet.getActivityLevel(),
        pet.getSterilized(),
        pet.getCurrentWeightKg(),
        referenceWeight,
        basePercentage,
        adjusted,
        dailyGrams,
        rationale,
        mealPlan
    );
  }

  private List<MealPlanItem> buildMealPlan(double dailyGrams, LifeStage stage) {
    // Puppy ratios differ slightly — more bone for development
    if (stage == LifeStage.PUPPY || stage == LifeStage.JUVENILE) {
      return List.of(
          item("Muscle meat",     55, dailyGrams, "Chicken, turkey, beef, lamb"),
          item("Raw meaty bone",  20, dailyGrams, "Chicken frames, lamb ribs — ground for small pups"),
          item("Organ",           10, dailyGrams, "Liver (5 %), kidney / spleen (5 %)"),
          item("Vegetables",       8, dailyGrams, "Leafy greens, carrots, zucchini — blended"),
          item("Eggs",             5, dailyGrams, "Whole raw egg 3–4×/week"),
          item("Seeds / fruit",    2, dailyGrams, "Flaxseed, blueberries")
      );
    }
    return List.of(
        item("Muscle meat",     60, dailyGrams, "Chicken, turkey, beef, lamb, pork"),
        item("Raw meaty bone",  15, dailyGrams, "Chicken necks/frames, lamb ribs"),
        item("Organ",          10, dailyGrams, "Liver (5 %), secreting organs (5 %)"),
        item("Vegetables",     10, dailyGrams, "Leafy greens, broccoli, carrot — blended"),
        item("Eggs / dairy",    3, dailyGrams, "Whole eggs, kefir, yoghurt"),
        item("Seeds / fruit",   2, dailyGrams, "Flaxseed, chia, blueberries")
    );
  }

  private MealPlanItem item(String component, double pct, double dailyGrams, String desc) {
    return new MealPlanItem(component, pct, Math.round(dailyGrams * pct / 100.0 * 10.0) / 10.0, desc);
  }

  private String buildRationale(Pet pet, double base, double adjusted) {
    StringBuilder sb = new StringBuilder();
    sb.append(String.format("Base %.1f%% for %s %s. ", base, pet.getLifeStage(), pet.getSpecies()));
    if (pet.getLifeStage() != LifeStage.PUPPY) {
      sb.append(String.format("Activity (%s) adjustment applied. ", pet.getActivityLevel()));
      if (pet.getBreedSize() != BreedSize.NOT_APPLICABLE) {
        sb.append(String.format("Breed size (%s) adjustment applied. ", pet.getBreedSize()));
      }
      if (Boolean.TRUE.equals(pet.getSterilized())) {
        sb.append("Sterilised −0.20%% applied. ");
      }
    }
    if (pet.getTargetWeightKg() != null) {
      sb.append(String.format("Using target weight %.3f kg as reference. ", pet.getTargetWeightKg().doubleValue()));
    }
    sb.append(String.format("Final: %.2f%% → %.0fg/day.", adjusted, (adjusted / 100.0) * (
        pet.getTargetWeightKg() != null ? pet.getTargetWeightKg() : pet.getCurrentWeightKg()
    ).doubleValue() * 1000));
    return sb.toString();
  }
}
