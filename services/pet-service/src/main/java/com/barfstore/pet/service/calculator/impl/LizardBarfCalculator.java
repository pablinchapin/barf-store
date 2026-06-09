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
 * BARF / raw diet calculator for lizards.
 * Lizards vary enormously by species (bearded dragon vs iguana vs chameleon),
 * so this models a general insectivore/omnivore pattern — the most common
 * pet lizard profile (bearded dragon baseline).
 * Base % of body weight per day:
 *   JUVENILE → 10 %  (high growth demand, mostly insects)
 *   ADULT    →  5 %  (mixed insect + vegetation)
 *   SENIOR   →  3 %  (reduced metabolism)
 * Activity multipliers:
 *   SEDENTARY / LOW  → 0.85
 *   MODERATE         → 1.00
 *   HIGH / VERY_HIGH → 1.10
 * Sterilised: −0.30 % (rare but supported)
 * Juvenile composition (insectivore phase — 80 % protein):
 *   Live / frozen insects   80 %  (crickets, dubia roaches, mealworms)
 *   Leafy greens            15 %  (collard, mustard greens — calcium source)
 *   Fruit                    5 %  (papaya, mango — occasional)
 * Adult composition (omnivore phase — 50/50):
 *   Live / frozen insects   40 %  (crickets, dubia roaches)
 *   Leafy greens            40 %  (collard, dandelion, endive)
 *   Vegetables              15 %  (squash, bell pepper, zucchini)
 *   Fruit                    5 %  (papaya, berries — max 2×/week)
 */
@Component
public class LizardBarfCalculator implements BarfCalculator {

  @Override
  public boolean supports(Species species) {
    return Species.LIZARD == species;
  }

  @Override
  public DietRecommendationResponse calculate(Pet pet) {

    BigDecimal referenceWeight = pet.getTargetWeightKg() != null
        ? pet.getTargetWeightKg()
        : pet.getCurrentWeightKg();

    double refKg = referenceWeight.doubleValue();

    double basePercentage = switch (pet.getLifeStage()) {
      case JUVENILE -> 10.0;
      case ADULT    ->  5.0;
      case SENIOR   ->  3.0;
      default       ->  5.0;
    };

    double actMult = switch (pet.getActivityLevel()) {
      case SEDENTARY, LOW    -> 0.85;
      case MODERATE          -> 1.00;
      case HIGH, VERY_HIGH   -> 1.10;
    };

    double adjusted = basePercentage * actMult;

    if (Boolean.TRUE.equals(pet.getSterilized())) {
      adjusted -= 0.30;
    }

    adjusted = Math.max(adjusted, 1.0);
    double dailyGrams = (adjusted / 100.0) * refKg * 1000.0;

    List<MealPlanItem> mealPlan = buildMealPlan(dailyGrams, pet.getLifeStage());

    String rationale = String.format(
        "Lizard raw diet (insectivore/omnivore profile). Base %.1f%% for %s. " +
            "Activity modifier %.2fx.%s Final: %.2f%% → %.1fg/day. " +
            "Dust insects with calcium supplement 5×/week, D3 2×/week.",
        basePercentage, pet.getLifeStage(), actMult,
        Boolean.TRUE.equals(pet.getSterilized()) ? " Sterilised −0.30%% applied." : "",
        adjusted, dailyGrams
    );

    return new DietRecommendationResponse(
        pet.getId(), pet.getName(), pet.getSpecies(),
        pet.getLifeStage(), pet.getBreedSize(), pet.getActivityLevel(),
        pet.getSterilized(), pet.getCurrentWeightKg(), referenceWeight,
        basePercentage, adjusted, dailyGrams, rationale, mealPlan
    );
  }

  private List<MealPlanItem> buildMealPlan(double dailyGrams, LifeStage stage) {
    if (stage == LifeStage.JUVENILE) {
      return List.of(
          item("Live / frozen insects", 80, dailyGrams,
              "Crickets, dubia roaches, mealworms — gut-loaded"),
          item("Leafy greens",           15, dailyGrams,
              "Collard greens, mustard greens — calcium-rich"),
          item("Fruit",                   5, dailyGrams,
              "Papaya, mango — 2×/week maximum")
      );
    }
    return List.of(
        item("Live / frozen insects", 40, dailyGrams,
            "Crickets, dubia roaches — gut-loaded, calcium-dusted"),
        item("Leafy greens",          40, dailyGrams,
            "Collard, dandelion greens, endive — staple base"),
        item("Vegetables",            15, dailyGrams,
            "Butternut squash, bell pepper, zucchini"),
        item("Fruit",                  5, dailyGrams,
            "Papaya, blueberries — occasional treat, max 2×/week")
    );
  }

  private MealPlanItem item(String c, double pct, double daily, String d) {
    return new MealPlanItem(c, pct, Math.round(daily * pct / 100.0 * 100.0) / 100.0, d);
  }
}

