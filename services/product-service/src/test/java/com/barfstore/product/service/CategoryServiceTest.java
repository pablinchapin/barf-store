package com.barfstore.product.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.barfstore.common.exception.ConflictException;
import com.barfstore.common.exception.ResourceNotFoundException;
import com.barfstore.product.dto.request.CategoryRequest;
import com.barfstore.product.dto.response.CategoryResponse;
import com.barfstore.product.model.AnimalType;
import com.barfstore.product.model.Category;
import com.barfstore.product.repository.AnimalTypeRepository;
import com.barfstore.product.repository.CategoryRepository;
import com.barfstore.product.service.impl.CategoryServiceImpl;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
@DisplayName("CategoryService — Unit Tests")
public class CategoryServiceTest {

  @Mock private CategoryRepository categoryRepository;
  @Mock private AnimalTypeRepository animalTypeRepository;

  @InjectMocks private CategoryServiceImpl categoryService;

  private AnimalType animalType;
  private Category category;

  @BeforeEach
  void setUp() {
    animalType = AnimalType.builder().name("Dog").slug("dog").active(true).build();
    ReflectionTestUtils.setField(animalType, "id", 1L);

    category =
        Category.builder()
            .name("Proteins")
            .slug("proteins")
            .animalType(animalType)
            .active(true)
            .build();
    ReflectionTestUtils.setField(category, "id", 1L);
  }

  // ── findAll ───────────────────────────────────────────────────────
  @Test
  @DisplayName("findAll with no slug → returns all active categories ordered by name")
  void findAll_noSlug_returnsAllActive() {
    when(categoryRepository.findByActiveTrueOrderByName()).thenReturn(List.of(category));

    List<CategoryResponse> result = categoryService.findAll(null);

    assertThat(result).hasSize(1);
    assertThat(result.get(0).name()).isEqualTo("Proteins");
    verify(categoryRepository).findByActiveTrueOrderByName();
    verify(categoryRepository, never()).findByAnimalTypeSlugAndActiveTrue(any());
  }

  @Test
  @DisplayName("findAll with animalTypeSlug → filters by animal type")
  void findAll_withSlug_filtersByAnimalType() {
    when(categoryRepository.findByAnimalTypeSlugAndActiveTrue("dog")).thenReturn(List.of(category));

    List<CategoryResponse> result = categoryService.findAll("dog");

    assertThat(result).hasSize(1);
    assertThat(result.get(0).animalType().slug()).isEqualTo("dog");
    verify(categoryRepository).findByAnimalTypeSlugAndActiveTrue("dog");
    verify(categoryRepository, never()).findByActiveTrueOrderByName();
  }

  // ── findById ──────────────────────────────────────────────────────
  @Test
  @DisplayName("findById → returns category when found")
  void findById_success() {
    when(categoryRepository.findById(1L)).thenReturn(Optional.of(category));

    CategoryResponse result = categoryService.findById(1L);

    assertThat(result.id()).isEqualTo(1L);
    assertThat(result.slug()).isEqualTo("proteins");
  }

  @Test
  @DisplayName("findById → throws ResourceNotFoundException when not found")
  void findById_notFound_throws() {
    when(categoryRepository.findById(99L)).thenReturn(Optional.empty());

    assertThatThrownBy(() -> categoryService.findById(99L))
        .isInstanceOf(ResourceNotFoundException.class)
        .hasMessageContaining("99");
  }

  // ── create ────────────────────────────────────────────────────────
  @Test
  @DisplayName("create → saves category with correct slug")
  void create_success_withCorrectSlug() {
    var request = new CategoryRequest("Raw Meaty Bones", 1L, "Bones for dogs");

    when(animalTypeRepository.findById(1L)).thenReturn(Optional.of(animalType));
    when(categoryRepository.existsBySlug("raw-meaty-bones")).thenReturn(false);
    when(categoryRepository.save(any()))
        .thenAnswer(
            inv -> {
              Category c = inv.getArgument(0);
              ReflectionTestUtils.setField(c, "id", 2L);
              return c;
            });

    CategoryResponse result = categoryService.create(request);

    assertThat(result.name()).isEqualTo("Raw Meaty Bones");
    assertThat(result.slug()).isEqualTo("raw-meaty-bones");
    assertThat(result.animalType().slug()).isEqualTo("dog");
  }

  @Test
  @DisplayName("create → slugifies name correctly (special chars, spaces, uppercase)")
  void create_slugifiesNameCorrectly() {
    var request = new CategoryRequest("Órganos & Vísceras!", 1L, null);

    when(animalTypeRepository.findById(1L)).thenReturn(Optional.of(animalType));
    when(categoryRepository.existsBySlug(anyString())).thenReturn(false);
    when(categoryRepository.save(any()))
        .thenAnswer(
            inv -> {
              Category c = inv.getArgument(0);
              ReflectionTestUtils.setField(c, "id", 3L);
              return c;
            });

    CategoryResponse result = categoryService.create(request);

    // Should not start or end with a dash
    assertThat(result.slug()).doesNotStartWith("-");
    assertThat(result.slug()).doesNotEndWith("-");
    assertThat(result.slug()).doesNotContain(" ");
  }

  @Test
  @DisplayName("create → throws ConflictException when slug already exists")
  void create_throwsConflict_whenSlugExists() {
    var request = new CategoryRequest("Proteins", 1L, null);

    when(animalTypeRepository.findById(1L)).thenReturn(Optional.of(animalType));
    when(categoryRepository.existsBySlug("proteins")).thenReturn(true);

    assertThatThrownBy(() -> categoryService.create(request))
        .isInstanceOf(ConflictException.class)
        .hasMessageContaining("slug already exists");

    verify(categoryRepository, never()).save(any());
  }

  @Test
  @DisplayName("create → throws ResourceNotFoundException when animal type not found")
  void create_throwsNotFound_whenAnimalTypeMissing() {
    var request = new CategoryRequest("Test", 99L, null);

    when(animalTypeRepository.findById(99L)).thenReturn(Optional.empty());

    assertThatThrownBy(() -> categoryService.create(request))
        .isInstanceOf(ResourceNotFoundException.class)
        .hasMessageContaining("AnimalType not found");
  }

  // ── update ────────────────────────────────────────────────────────
  @Test
  @DisplayName("update → updates category fields")
  void update_success() {
    var request = new CategoryRequest("Updated Proteins", 1L, "Updated description");

    when(categoryRepository.findById(1L)).thenReturn(Optional.of(category));
    when(animalTypeRepository.findById(1L)).thenReturn(Optional.of(animalType));
    when(categoryRepository.save(any())).thenReturn(category);

    CategoryResponse result = categoryService.update(1L, request);

    assertThat(result).isNotNull();
    verify(categoryRepository).save(category);
  }

  @Test
  @DisplayName("update → throws ResourceNotFoundException when category not found")
  void update_throwsNotFound_whenCategoryMissing() {
    var request = new CategoryRequest("Updated", 1L, null);

    when(categoryRepository.findById(99L)).thenReturn(Optional.empty());

    assertThatThrownBy(() -> categoryService.update(99L, request))
        .isInstanceOf(ResourceNotFoundException.class);
  }
}
