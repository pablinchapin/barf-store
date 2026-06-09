package com.barfstore.pet.service.calculator;

import com.barfstore.pet.dto.response.DietRecommendationResponse;
import com.barfstore.pet.model.Pet;
import com.barfstore.pet.model.Species;

/**
 * Calculates BARF (Biologically Appropriate Raw Food) diet recommendations.
 * BARF is expressed as a percentage of the animal's body weight per day.
 */
public interface BarfCalculator {

  /**
   * Returns a full diet recommendation for the given pet.
   * The reference weight used is target_weight if set, otherwise current_weight.
   */
  DietRecommendationResponse calculate(Pet pet);
  /**
   * Returns true if this calculator handles the given species.
   */
  boolean supports(Species species);

}

