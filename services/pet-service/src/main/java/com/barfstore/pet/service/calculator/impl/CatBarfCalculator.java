package com.barfstore.pet.service.calculator.impl;

import com.barfstore.pet.dto.MealPlanItem;
import com.barfstore.pet.dto.response.DietRecommendationResponse;
import com.barfstore.pet.model.LifeStage;
import com.barfstore.pet.model.Pet;
import com.barfstore.pet.model.Species;
import com.barfstore.pet.service.calculator.BarfCalculator;
import java.math.BigDecimal;
import java.util.List;
import org.springframework.stereotype.Component;

/**
 * BARF calculator for cats.
 *
 * Cats are obligate carnivores — their diet is higher in protein and fat,
 * lower in carbohydrates than dogs.
 *
 * Base % by life stage:
 *   KITTEN  → 8–10 % (9 %)
 *   JUVENILE→ 5 %
 *   ADULT   → 2–3 % (2.5 %)
 *   SENIOR  → 2.0 % (older cats often need slightly more protein)
 *
 * Activity multipliers (adult/senior):
 *   SEDENTARY  → 0.80
 *   LOW        → 0.90
 *   MODERATE   → 1.00
 *   HIGH       → 1.10
 *   VERY_HIGH  → 1.20
 *
 * Sterilised: −0.15 %
 *
 * Composition (obligate carnivore — minimal plant matter):
 *   Muscle meat     70 %
 *   Raw meaty bone  10 %
 *   Organ           15 % (10 % liver, 5 % heart / kidney)
 *   Fish              3 %   (omega-3 source)
 *   Eggs              2 %
 */
@Component
public class CatBarfCalculator implements BarfCalculator {

  @Override
  public boolean supports(Species species) {
    return Species.CAT == species;
  }

  @Override
  public DietRecommendationResponse calculate(Pet pet) {

    BigDecimal referenceWeight = pet.getTargetWeightKg() != null
        ? pet.getTargetWeightKg()
        : pet.getCurrentWeightKg();

    double refKg = referenceWeight.doubleValue();

    double basePercentage = switch (pet.getLifeStage()) {
      case KITTEN   -> 9.0;
      case JUVENILE -> 5.0;
      case ADULT    -> 2.5;
      case SENIOR   -> 2.0;
      default       -> 2.5;
    };

    double adjusted = basePercentage;

    if (pet.getLifeStage() != LifeStage.KITTEN && pet.getLifeStage() != LifeStage.JUVENILE) {
      double actMult = switch (pet.getActivityLevel()) {
        case SEDENTARY -> 0.80;
        case LOW       -> 0.90;
        case MODERATE  -> 1.00;
        case HIGH      -> 1.10;
        case VERY_HIGH -> 1.20;
      };
      adjusted *= actMult;

      if (Boolean.TRUE.equals(pet.getSterilized())) {
        adjusted -= 0.15;
      }
    }

    adjusted = Math.max(adjusted, 1.0);
    double dailyGrams = (adjusted / 100.0) * refKg * 1000.0;

    List<MealPlanItem> mealPlan = buildMealPlan(dailyGrams, pet.getLifeStage());
    String rationale = buildRationale(pet, basePercentage, adjusted, referenceWeight);

    return new DietRecommendationResponse(
        pet.getId(), pet.getName(), pet.getSpecies(),
        pet.getLifeStage(), pet.getBreedSize(), pet.getActivityLevel(),
        pet.getSterilized(), pet.getCurrentWeightKg(), referenceWeight,
        basePercentage, adjusted, dailyGrams, rationale, mealPlan
    );
  }

  private List<MealPlanItem> buildMealPlan(double dailyGrams, LifeStage stage) {
    if (stage == LifeStage.KITTEN || stage == LifeStage.JUVENILE) {
      return List.of(
          item("Muscle meat",     65, dailyGrams, "Chicken, rabbit, turkey — finely minced"),
          item("Organ",           18, dailyGrams, "Liver (10 %), heart / kidney (8 %)"),
          item("Raw meaty bone",  12, dailyGrams, "Ground chicken bone or soft bone"),
          item("Fish",             3, dailyGrams, "Sardine, mackerel — 2×/week"),
          item("Eggs",             2, dailyGrams, "Egg yolk 2–3×/week")
      );
    }
    return List.of(
        item("Muscle meat",     70, dailyGrams, "Chicken, rabbit, turkey, beef heart"),
        item("Organ",          15, dailyGrams, "Liver (10 %), kidney / heart (5 %)"),
        item("Raw meaty bone", 10, dailyGrams, "Chicken necks, wings — whole or ground"),
        item("Fish",            3, dailyGrams, "Sardine, mackerel — 2×/week for omega-3"),
        item("Eggs",            2, dailyGrams, "Egg yolk 2×/week")
    );
  }

  private MealPlanItem item(String c, double pct, double daily, String d) {
    return new MealPlanItem(c, pct, Math.round(daily * pct / 100.0 * 10.0) / 10.0, d);
  }

  private String buildRationale(Pet pet, double base, double adjusted, BigDecimal ref) {
    StringBuilder sb = new StringBuilder();
    sb.append(String.format("Obligate carnivore protocol. Base %.1f%% for %s cat. ", base, pet.getLifeStage()));
    if (pet.getLifeStage() != LifeStage.KITTEN) {
      sb.append(String.format("Activity (%s) modifier applied. ", pet.getActivityLevel()));
      if (Boolean.TRUE.equals(pet.getSterilized())) sb.append("Sterilised −0.15%% applied. ");
    }
    sb.append(String.format("Ref weight: %.3f kg. Final: %.2f%% → %.0fg/day.",
        ref.doubleValue(), adjusted, (adjusted / 100.0) * ref.doubleValue() * 1000));
    return sb.toString();
  }

}
