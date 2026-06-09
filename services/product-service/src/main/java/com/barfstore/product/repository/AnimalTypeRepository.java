package com.barfstore.product.repository;

import com.barfstore.product.model.AnimalType;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AnimalTypeRepository extends JpaRepository<AnimalType, Long> {

  List<AnimalType> findByActiveTrue();

  Optional<AnimalType> findBySlug(String slug);

  boolean existsBySlug(String slug);
}
