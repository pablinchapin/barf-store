package com.barfstore.product.service.impl;

import com.barfstore.common.exception.ConflictException;
import com.barfstore.common.exception.ResourceNotFoundException;
import com.barfstore.product.dto.request.CategoryRequest;
import com.barfstore.product.dto.response.CategoryResponse;
import com.barfstore.product.model.AnimalType;
import com.barfstore.product.model.Category;
import com.barfstore.product.repository.AnimalTypeRepository;
import com.barfstore.product.repository.CategoryRepository;
import com.barfstore.product.service.CategoryService;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CategoryServiceImpl implements CategoryService {

  private final CategoryRepository categoryRepository;
  private final AnimalTypeRepository animalTypeRepository;

  public CategoryServiceImpl(
      CategoryRepository categoryRepository, AnimalTypeRepository animalTypeRepository) {
    this.categoryRepository = categoryRepository;
    this.animalTypeRepository = animalTypeRepository;
  }

  @Override
  @Transactional(readOnly = true)
  public List<CategoryResponse> findAll(String animalTypeSlug) {
    var categories =
        animalTypeSlug != null
            ? categoryRepository.findByAnimalTypeSlugAndActiveTrue(animalTypeSlug)
            : categoryRepository.findByActiveTrueOrderByName();

    return categories.stream().map(ProductMapper::toResponse).toList();
  }

  @Override
  @Transactional(readOnly = true)
  public CategoryResponse findById(Long id) {
    return ProductMapper.toResponse(findCategory(id));
  }

  @Override
  @Transactional
  public CategoryResponse create(CategoryRequest request) {
    AnimalType animalType =
        animalTypeRepository
            .findById(request.animalTypeId())
            .orElseThrow(
                () ->
                    new ResourceNotFoundException(
                        "AnimalType not found: {}", request.animalTypeId()));

    String slug = slugify(request.name());
    if (categoryRepository.existsBySlug(slug)) {
      throw new ConflictException("Category slug already exists: {}", slug);
    }

    Category category =
        Category.builder()
            .name(request.name())
            .slug(slug)
            .animalType(animalType)
            .description(request.description())
            .build();

    return ProductMapper.toResponse(categoryRepository.save(category));
  }

  @Override
  @Transactional
  public CategoryResponse update(Long id, CategoryRequest request) {
    Category category = findCategory(id);
    AnimalType animalType =
        animalTypeRepository
            .findById(request.animalTypeId())
            .orElseThrow(
                () ->
                    new ResourceNotFoundException(
                        "AnimalType not found: {}", request.animalTypeId()));

    category.setName(request.name());
    category.setSlug(slugify(request.name()));
    category.setAnimalType(animalType);
    category.setDescription(request.description());

    return ProductMapper.toResponse(categoryRepository.save(category));
  }

  // ── private helpers ───────────────────────────────────────────────

  private Category findCategory(Long id) {
    return categoryRepository
        .findById(id)
        .orElseThrow(() -> new ResourceNotFoundException("Category not found: {}", id));
  }

  private String slugify(String name) {
    return name.toLowerCase().replaceAll("[^a-z0-9]+", "-").replaceAll("^-|-$", "");
  }
}
