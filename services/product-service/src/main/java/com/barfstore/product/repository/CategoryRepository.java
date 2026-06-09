package com.barfstore.product.repository;

import com.barfstore.product.model.Category;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CategoryRepository extends JpaRepository<Category, Long> {

  List<Category> findByActiveTrueOrderByName();

  List<Category> findByAnimalTypeSlugAndActiveTrue(String animalTypeSlug);

  Optional<Category> findBySlug(String slug);

  boolean existsBySlug(String slug);
}
