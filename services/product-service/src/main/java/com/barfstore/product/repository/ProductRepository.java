package com.barfstore.product.repository;

import com.barfstore.product.model.Product;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ProductRepository extends JpaRepository<Product, Long> {

  Optional<Product> findBySlug(String slug);

  boolean existsBySlug(String slug);

  Page<Product> findByActiveTrue(Pageable pageable);

  Page<Product> findByCategoryIdAndActiveTrue(Long categoryId, Pageable pageable);

  // Custom: filter by animal type slug — traverses product → category → animalType
  @Query(
      """
            SELECT p FROM Product p
            JOIN p.category c
            JOIN c.animalType a
            WHERE a.slug = :animalTypeSlug
            AND (:active IS NULL OR p.active = :active)
            """)
  Page<Product> findByAnimalTypeSlug(
      @Param("animalTypeSlug") String animalTypeSlug,
      @Param("active") Boolean active,
      Pageable pageable);
}
