package com.barfstore.pet.service.calculator.impl;

import com.barfstore.pet.dto.MealPlanItem;
import com.barfstore.pet.dto.response.DietRecommendationResponse;
import com.barfstore.pet.model.Pet;
import com.barfstore.pet.model.Species;
import com.barfstore.pet.service.calculator.BarfCalculator;
import java.math.BigDecimal;
import java.util.List;
import org.springframework.stereotype.Component;

/**
 * BARF / raw diet calculator for fish.
 *
 * Fish feeding guidelines are different: typically 1–3 % of body weight/day
 * for carnivorous species. We model a raw-based diet (frozen/fresh).
 *
 * Base %:
 *   JUVENILE → 3.0 %
 *   ADULT    → 2.0 %
 *   SENIOR   → 1.5 %
 *
 * Activity multipliers apply minimally for fish (water temp, tank size matter
 * more, but we provide a simplified model):
 *   SEDENTARY / LOW → 0.85
 *   MODERATE        → 1.00
 *   HIGH / VERY_HIGH→ 1.10
 */
@Component
public class FishBarfCalculator implements BarfCalculator {

  @Override
  public boolean supports(Species species) {
    return Species.FISH == species;
  }

  @Override
  public DietRecommendationResponse calculate(Pet pet) {

    BigDecimal referenceWeight = pet.getTargetWeightKg() != null
        ? pet.getTargetWeightKg()
        : pet.getCurrentWeightKg();

    double refKg = referenceWeight.doubleValue();
    double basePercentage = switch (pet.getLifeStage()) {
      case JUVENILE -> 3.0;
      case ADULT    -> 2.0;
      case SENIOR   -> 1.5;
      default       -> 2.0;
    };

    double actMult = switch (pet.getActivityLevel()) {
      case SEDENTARY, LOW    -> 0.85;
      case MODERATE          -> 1.00;
      case HIGH, VERY_HIGH   -> 1.10;
    };

    double adjusted = Math.max(basePercentage * actMult, 0.5);
    double dailyGrams = (adjusted / 100.0) * refKg * 1000.0;

    List<MealPlanItem> mealPlan = List.of(
        item("Frozen bloodworms / brine shrimp", 40, dailyGrams, "Primary protein source"),
        item("Raw fish flesh",                   30, dailyGrams, "Species-appropriate white fish"),
        item("Daphnia / copepods",               20, dailyGrams, "Natural live/frozen prey"),
        item("Spirulina / algae wafer",          10, dailyGrams, "Micronutrient supplement")
    );

    String rationale = String.format(
        "Fish raw diet — base %.1f%% for %s. Activity modifier %.2fx. " +
            "Final: %.2f%% → %.1fg/day. Feed 1–2× daily in small portions.",
        basePercentage, pet.getLifeStage(), actMult, adjusted, dailyGrams
    );

    return new DietRecommendationResponse(
        pet.getId(), pet.getName(), pet.getSpecies(),
        pet.getLifeStage(), pet.getBreedSize(), pet.getActivityLevel(),
        pet.getSterilized(), pet.getCurrentWeightKg(), referenceWeight,
        basePercentage, adjusted, dailyGrams, rationale, mealPlan
    );
  }

  private MealPlanItem item(String c, double pct, double daily, String d) {
    return new MealPlanItem(c, pct, Math.round(daily * pct / 100.0 * 100.0) / 100.0, d);
  }

}
