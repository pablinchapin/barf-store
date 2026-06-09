package com.barfstore.pet.repository;

import com.barfstore.pet.model.Pet;
import com.barfstore.pet.model.Species;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PetRepository extends JpaRepository<Pet, Long> {

  Page<Pet> findByCustomerId(Long customerId, Pageable pageable);
  Page<Pet> findByCustomerIdAndSpecies(Long customerId, Species species, Pageable pageable);
  Page<Pet> findBySpecies(Species species, Pageable pageable);
  Optional<Pet> findByIdAndCustomerId(Long id, Long customerId);
  long countByCustomerId(Long customerId);

}