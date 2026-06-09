package com.barfstore.pet.service.calculator;

import com.barfstore.common.exception.ApplicationException;
import com.barfstore.common.exception.ConflictException;
import com.barfstore.common.exception.ErrorCode;
import com.barfstore.pet.model.Species;
import java.util.List;
import org.springframework.stereotype.Component;

/**
 * Dispatches to the correct {@link BarfCalculator} based on species.
 * Spring injects all implementations automatically — adding a new species
 * only requires a new {@code @Component} implementing {@link BarfCalculator}.
 */
@Component
public class BarfCalculatorRegistry {

  private final List<BarfCalculator> calculators;

  public BarfCalculatorRegistry(List<BarfCalculator> calculators) {
    this.calculators = calculators;
  }

  public BarfCalculator forSpecies(Species species) {
    return calculators.stream()
        .filter(c -> c.supports(species))
        .findFirst()
        .orElseThrow(() -> new ConflictException("No BARF calculator available for species: {}", species));
  }
}

