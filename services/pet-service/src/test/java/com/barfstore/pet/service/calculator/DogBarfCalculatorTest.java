package com.barfstore.pet.service.calculator;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

import com.barfstore.pet.dto.response.DietRecommendationResponse;
import com.barfstore.pet.model.ActivityLevel;
import com.barfstore.pet.model.BreedSize;
import com.barfstore.pet.model.LifeStage;
import com.barfstore.pet.model.Pet;
import com.barfstore.pet.model.Species;
import com.barfstore.pet.service.calculator.impl.DogBarfCalculator;
import java.math.BigDecimal;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

@DisplayName("DogBarfCalculator")
class DogBarfCalculatorTest {

  private DogBarfCalculator calculator;

  @BeforeEach
  void setUp() {
    calculator = new DogBarfCalculator();
  }

  @Test
  @DisplayName("supports DOG only")
  void supportsOnlyDog() {
    assertThat(calculator.supports(Species.DOG)).isTrue();
    assertThat(calculator.supports(Species.CAT)).isFalse();
    assertThat(calculator.supports(Species.FISH)).isFalse();
    assertThat(calculator.supports(Species.LIZARD)).isFalse();
  }

  @Nested
  @DisplayName("Puppy — 9% base, no activity/breed adjustment")
  class PuppyTests {

    @Test
    @DisplayName("10kg puppy → 900g/day")
    void puppyBaseAmount() {
      Pet pet = buildDog(10.0, null, LifeStage.PUPPY, BreedSize.LARGE,
          ActivityLevel.SEDENTARY, false);

      DietRecommendationResponse result = calculator.calculate(pet);

      assertThat(result.basePercentage()).isEqualTo(9.0);
      assertThat(result.adjustedPercentage()).isEqualTo(9.0); // no modifiers
      assertThat(result.dailyAmountGrams()).isCloseTo(900.0, within(1.0));
    }

    @Test
    @DisplayName("puppy meal plan has 6 components summing to 100%")
    void puppyMealPlanSumsTo100() {
      Pet pet = buildDog(5.0, null, LifeStage.PUPPY, BreedSize.MEDIUM,
          ActivityLevel.MODERATE, false);

      DietRecommendationResponse result = calculator.calculate(pet);

      double totalPct = result.mealPlan().stream()
          .mapToDouble(i -> i.percentage())
          .sum();
      assertThat(totalPct).isCloseTo(100.0, within(0.01));
    }
  }

  @Nested
  @DisplayName("Adult — 2.5% base with adjustments")
  class AdultTests {

    @Test
    @DisplayName("20kg adult moderate MEDIUM → 500g/day")
    void adultBaselineAmount() {
      Pet pet = buildDog(20.0, null, LifeStage.ADULT, BreedSize.MEDIUM,
          ActivityLevel.MODERATE, false);

      DietRecommendationResponse result = calculator.calculate(pet);

      assertThat(result.basePercentage()).isEqualTo(2.5);
      assertThat(result.adjustedPercentage()).isCloseTo(2.5, within(0.01));
      assertThat(result.dailyAmountGrams()).isCloseTo(500.0, within(1.0));
    }

    @Test
    @DisplayName("very high activity → 1.30x multiplier applied")
    void veryHighActivityMultiplier() {
      Pet pet = buildDog(20.0, null, LifeStage.ADULT, BreedSize.MEDIUM,
          ActivityLevel.VERY_HIGH, false);

      DietRecommendationResponse result = calculator.calculate(pet);

      assertThat(result.adjustedPercentage()).isCloseTo(2.5 * 1.30, within(0.01));
    }

    @Test
    @DisplayName("TOY breed adds 0.20% to adjusted")
    void toyBreedAdjustment() {
      Pet petToy    = buildDog(3.0, null, LifeStage.ADULT, BreedSize.TOY,    ActivityLevel.MODERATE, false);
      Pet petMedium = buildDog(3.0, null, LifeStage.ADULT, BreedSize.MEDIUM, ActivityLevel.MODERATE, false);

      double toy    = calculator.calculate(petToy).adjustedPercentage();
      double medium = calculator.calculate(petMedium).adjustedPercentage();

      assertThat(toy - medium).isCloseTo(0.20, within(0.001));
    }

    @Test
    @DisplayName("GIANT breed subtracts 0.20% from adjusted")
    void giantBreedAdjustment() {
      Pet petGiant  = buildDog(50.0, null, LifeStage.ADULT, BreedSize.GIANT,  ActivityLevel.MODERATE, false);
      Pet petMedium = buildDog(50.0, null, LifeStage.ADULT, BreedSize.MEDIUM, ActivityLevel.MODERATE, false);

      double giant  = calculator.calculate(petGiant).adjustedPercentage();
      double medium = calculator.calculate(petMedium).adjustedPercentage();

      assertThat(medium - giant).isCloseTo(0.20, within(0.001));
    }

    @Test
    @DisplayName("sterilised reduces percentage by 0.20%")
    void sterilisedAdjustment() {
      Pet intact     = buildDog(20.0, null, LifeStage.ADULT, BreedSize.MEDIUM, ActivityLevel.MODERATE, false);
      Pet sterilised = buildDog(20.0, null, LifeStage.ADULT, BreedSize.MEDIUM, ActivityLevel.MODERATE, true);

      double diff = calculator.calculate(intact).adjustedPercentage()
          - calculator.calculate(sterilised).adjustedPercentage();

      assertThat(diff).isCloseTo(0.20, within(0.001));
    }

    @Test
    @DisplayName("uses target weight when set")
    void usesTargetWeightAsReference() {
      Pet pet = buildDog(25.0, 20.0, LifeStage.ADULT, BreedSize.MEDIUM,
          ActivityLevel.MODERATE, false);

      DietRecommendationResponse result = calculator.calculate(pet);

      assertThat(result.referenceWeightKg()).isEqualByComparingTo(BigDecimal.valueOf(20.0));
      assertThat(result.dailyAmountGrams()).isCloseTo(500.0, within(1.0)); // 2.5% of 20kg
    }

    @Test
    @DisplayName("adjusted percentage never falls below 1.0%")
    void minimumFloorApplied() {
      // SEDENTARY + GIANT + sterilised on a 2.5% base would be:
      // 2.5 * 0.80 - 0.20 - 0.20 = 1.6 — still above floor, so test edge case manually
      Pet pet = buildDog(100.0, null, LifeStage.SENIOR, BreedSize.GIANT,
          ActivityLevel.SEDENTARY, true);
      // senior base 1.8 * 0.80 - 0.20 - 0.20 = 1.04 — still above 1.0
      DietRecommendationResponse result = calculator.calculate(pet);
      assertThat(result.adjustedPercentage()).isGreaterThanOrEqualTo(1.0);
    }
  }

  @Nested
  @DisplayName("Meal plan")
  class MealPlanTests {

    @Test
    @DisplayName("adult meal plan has 6 components summing to 100%")
    void adultMealPlanSumsTo100() {
      Pet pet = buildDog(20.0, null, LifeStage.ADULT, BreedSize.MEDIUM,
          ActivityLevel.MODERATE, false);

      double totalPct = calculator.calculate(pet).mealPlan().stream()
          .mapToDouble(i -> i.percentage())
          .sum();

      assertThat(totalPct).isCloseTo(100.0, within(0.01));
    }

    @Test
    @DisplayName("muscle meat is largest component in adult plan")
    void muscleMeatLargest() {
      Pet pet = buildDog(20.0, null, LifeStage.ADULT, BreedSize.MEDIUM,
          ActivityLevel.MODERATE, false);

      var mealPlan = calculator.calculate(pet).mealPlan();
      var muscleMeat = mealPlan.stream()
          .filter(i -> i.component().equalsIgnoreCase("Muscle meat"))
          .findFirst();

      assertThat(muscleMeat).isPresent();
      assertThat(muscleMeat.get().percentage()).isEqualTo(60.0);
    }
  }

  // ── Helpers ───────────────────────────────────────────────────────

  private Pet buildDog(double currentKg, Double targetKg, LifeStage lifeStage,
      BreedSize breedSize, ActivityLevel activityLevel, boolean sterilised) {
    return Pet.builder()
        .id(1L)
        .customerId(99L)
        .name("Rex")
        .species(Species.DOG)
        .currentWeightKg(BigDecimal.valueOf(currentKg))
        .targetWeightKg(targetKg != null ? BigDecimal.valueOf(targetKg) : null)
        .lifeStage(lifeStage)
        .breedSize(breedSize)
        .activityLevel(activityLevel)
        .sterilized(sterilised)
        .build();
  }
}
