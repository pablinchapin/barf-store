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
 * BARF / raw diet calculator for birds.
 *
 * Models a general psittacine (parrot family) profile — the most common
 * pet bird category. Raptors and soft-bills have very different needs
 * and would warrant their own calculators in the future.
 *
 * Birds have a very high metabolic rate relative to body weight.
 *
 * Base % of body weight per day:
 *   JUVENILE → 20 %  (rapid feather/bone development, frequent feeding)
 *   ADULT    → 10 %  (psittacine baseline — split across 2–3 meals)
 *   SENIOR   →  8 %  (reduced activity, risk of obesity)
 *
 * Activity multipliers:
 *   SEDENTARY / LOW  → 0.85  (clipped wings, small cage)
 *   MODERATE         → 1.00  (free-flight indoors)
 *   HIGH / VERY_HIGH → 1.15  (outdoor aviary, trained fliers)
 *
 * Sterilised: −0.50 % (birds sterilised rarely but supported)
 *
 * Juvenile composition (high protein for growth):
 *   Fresh fruit          35 %  (papaya, mango, berries, apple)
 *   Vegetables           30 %  (leafy greens, carrot, bell pepper)
 *   Seeds / nuts         15 %  (hemp, sunflower — unsalted, raw)
 *   Sprouts / legumes    15 %  (sprouted lentils, chickpeas)
 *   Eggs / insects        5 %  (hard-boiled egg, mealworms — protein boost)
 *
 * Adult composition (varied omnivore — 80 % plant / 20 % protein):
 *   Fresh fruit          30 %  (papaya, pomegranate, berries, melon)
 *   Vegetables           30 %  (leafy greens, broccoli, sweet potato)
 *   Seeds / nuts         20 %  (hemp, pumpkin, walnut — raw, unsalted)
 *   Sprouts / legumes    10 %  (sprouted lentils, mung beans)
 *   Eggs / insects       10 %  (hard-boiled egg 3×/week, mealworms)
 *
 * Note: No avocado, chocolate, onion, garlic, caffeine — all toxic to birds.
 */
@Component
public class BirdBarfCalculator implements BarfCalculator {

  @Override
  public boolean supports(Species species) {
    return Species.BIRD == species;
  }

  @Override
  public DietRecommendationResponse calculate(Pet pet) {

    BigDecimal referenceWeight = pet.getTargetWeightKg() != null
        ? pet.getTargetWeightKg()
        : pet.getCurrentWeightKg();

    double refKg = referenceWeight.doubleValue();

    double basePercentage = switch (pet.getLifeStage()) {
      case JUVENILE        -> 20.0;
      case PUPPY, KITTEN   -> 20.0; // map young stages to juvenile rate
      case ADULT           -> 10.0;
      case SENIOR          ->  8.0;
    };

    double actMult = switch (pet.getActivityLevel()) {
      case SEDENTARY, LOW    -> 0.85;
      case MODERATE          -> 1.00;
      case HIGH, VERY_HIGH   -> 1.15;
    };

    double adjusted = basePercentage * actMult;

    if (Boolean.TRUE.equals(pet.getSterilized())) {
      adjusted -= 0.50;
    }

    adjusted = Math.max(adjusted, 3.0); // floor higher than mammals — birds need frequent feeding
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
    if (stage == LifeStage.JUVENILE || stage == LifeStage.PUPPY || stage == LifeStage.KITTEN) {
      return List.of(
          item("Fresh fruit",       35, dailyGrams,
              "Papaya, mango, berries, apple — chop finely"),
          item("Vegetables",        30, dailyGrams,
              "Leafy greens, carrot, bell pepper — no avocado or onion"),
          item("Seeds / nuts",      15, dailyGrams,
              "Hemp, sunflower — raw and unsalted only"),
          item("Sprouts / legumes", 15, dailyGrams,
              "Sprouted lentils, chickpeas — rinsed well"),
          item("Eggs / insects",     5, dailyGrams,
              "Hard-boiled egg or mealworms — 3–4×/week protein boost")
      );
    }
    return List.of(
        item("Fresh fruit",       30, dailyGrams,
            "Papaya, pomegranate, berries, melon — variety daily"),
        item("Vegetables",        30, dailyGrams,
            "Leafy greens, broccoli, sweet potato — no avocado, onion, garlic"),
        item("Seeds / nuts",      20, dailyGrams,
            "Hemp, pumpkin seed, walnut — raw and unsalted"),
        item("Sprouts / legumes", 10, dailyGrams,
            "Sprouted mung beans, lentils — excellent bioavailability"),
        item("Eggs / insects",    10, dailyGrams,
            "Hard-boiled egg 3×/week, mealworms for enrichment")
    );
  }

  private MealPlanItem item(String c, double pct, double daily, String d) {
    return new MealPlanItem(c, pct, Math.round(daily * pct / 100.0 * 100.0) / 100.0, d);
  }

  private String buildRationale(Pet pet, double base, double adjusted, BigDecimal ref) {
    return String.format(
        "Psittacine (parrot family) raw diet profile. Base %.1f%% for %s bird " +
            "(high metabolic rate). Activity (%s) modifier applied.%s " +
            "Ref weight: %.3f kg. Final: %.2f%% → %.1fg/day across 2–3 meals. " +
            "NEVER feed avocado, chocolate, onion, garlic, or caffeine.",
        base, pet.getLifeStage(), pet.getActivityLevel(),
        Boolean.TRUE.equals(pet.getSterilized()) ? " Sterilised −0.50%% applied." : "",
        ref.doubleValue(), adjusted, (adjusted / 100.0) * ref.doubleValue() * 1000
    );
  }
}
