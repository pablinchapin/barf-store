package com.barfstore.product.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.barfstore.common.dto.PageResponse;
import com.barfstore.common.exception.ConflictException;
import com.barfstore.common.exception.ResourceNotFoundException;
import com.barfstore.product.dto.request.ProductRequest;
import com.barfstore.product.dto.response.ProductResponse;
import com.barfstore.product.model.AnimalType;
import com.barfstore.product.model.Category;
import com.barfstore.product.model.Inventory;
import com.barfstore.product.model.Product;
import com.barfstore.product.repository.CategoryRepository;
import com.barfstore.product.repository.InventoryRepository;
import com.barfstore.product.repository.ProductRepository;
import com.barfstore.product.service.impl.ProductServiceImpl;
import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
@DisplayName("ProductService — Unit Tests")
class ProductServiceTest {

  @Mock private ProductRepository productRepository;
  @Mock private CategoryRepository categoryRepository;
  @Mock private InventoryRepository inventoryRepository;

  @InjectMocks private ProductServiceImpl productService;

  private Category category;
  private Product product;

  @BeforeEach
  void setUp() {
    AnimalType animalType = AnimalType.builder().name("Dog").slug("dog").active(true).build();
    ReflectionTestUtils.setField(animalType, "id", 1L);

    category =
        Category.builder()
            .name("Proteins")
            .slug("proteins")
            .animalType(animalType)
            .active(true)
            .build();
    ReflectionTestUtils.setField(category, "id", 1L);

    product =
        Product.builder()
            .name("Chicken necks 500g")
            .slug("chicken-necks-500g")
            .category(category)
            .price(new BigDecimal("4.99"))
            .weightGrams(500)
            .active(true)
            .build();
    ReflectionTestUtils.setField(product, "id", 1L);
  }

  // ── findAll ───────────────────────────────────────────────────────
  @Test
  @DisplayName("findAll with no filters → returns active products page")
  void findAll_noFilters_returnsPage() {
    var pageable = PageRequest.of(0, 20);
    var productPage = new PageImpl<>(List.of(product), pageable, 1);

    when(productRepository.findByActiveTrue(pageable)).thenReturn(productPage);

    PageResponse<ProductResponse> result = productService.findAll(null, null, pageable);

    assertThat(result.content()).hasSize(1);
    assertThat(result.totalElements()).isEqualTo(1);
    assertThat(result.content().get(0).name()).isEqualTo("Chicken necks 500g");
  }

  @Test
  @DisplayName("findAll with categoryId → delegates to category filter")
  void findAll_withCategoryId_filtersByCategory() {
    var pageable = PageRequest.of(0, 20);
    var productPage = new PageImpl<>(List.of(product), pageable, 1);

    when(productRepository.findByCategoryIdAndActiveTrue(1L, pageable)).thenReturn(productPage);

    PageResponse<ProductResponse> result = productService.findAll(1L, null, pageable);

    assertThat(result.content()).hasSize(1);
    verify(productRepository).findByCategoryIdAndActiveTrue(1L, pageable);
    verify(productRepository, never()).findByActiveTrue(any());
  }

  // ── findById ──────────────────────────────────────────────────────
  @Test
  @DisplayName("findById → returns product when found")
  void findById_success() {
    when(productRepository.findById(1L)).thenReturn(Optional.of(product));

    ProductResponse result = productService.findById(1L);

    assertThat(result.id()).isEqualTo(1L);
    assertThat(result.name()).isEqualTo("Chicken necks 500g");
    assertThat(result.price()).isEqualByComparingTo("4.99");
  }

  @Test
  @DisplayName("findById → throws ResourceNotFoundException when not found")
  void findById_notFound_throws() {
    when(productRepository.findById(99L)).thenReturn(Optional.empty());

    assertThatThrownBy(() -> productService.findById(99L))
        .isInstanceOf(ResourceNotFoundException.class)
        .hasMessageContaining("99");
  }

  // ── findBySlug ────────────────────────────────────────────────────
  @Test
  @DisplayName("findBySlug → returns product when slug matches")
  void findBySlug_success() {
    when(productRepository.findBySlug("chicken-necks-500g")).thenReturn(Optional.of(product));

    ProductResponse result = productService.findBySlug("chicken-necks-500g");

    assertThat(result.slug()).isEqualTo("chicken-necks-500g");
  }

  @Test
  @DisplayName("findBySlug → throws ResourceNotFoundException when not found")
  void findBySlug_notFound_throws() {
    when(productRepository.findBySlug("unknown")).thenReturn(Optional.empty());

    assertThatThrownBy(() -> productService.findBySlug("unknown"))
        .isInstanceOf(ResourceNotFoundException.class);
  }

  // ── create ────────────────────────────────────────────────────────
  @Test
  @DisplayName("create → saves product and bootstraps inventory at zero")
  void create_success_andBootstrapsInventory() {
    var request =
        new ProductRequest(
            "Chicken necks 500g", "Fresh chicken necks", 1L, new BigDecimal("4.99"), 500, null);

    when(categoryRepository.findById(1L)).thenReturn(Optional.of(category));
    when(productRepository.existsBySlug("chicken-necks-500g")).thenReturn(false);
    when(productRepository.save(any())).thenReturn(product);
    when(inventoryRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

    ProductResponse result = productService.create(request);

    assertThat(result.name()).isEqualTo("Chicken necks 500g");
    // Verify inventory was bootstrapped
    verify(inventoryRepository).save(any(Inventory.class));
  }

  @Test
  @DisplayName("create → throws ConflictException when slug already exists")
  void create_throwsConflict_whenSlugExists() {
    var request =
        new ProductRequest("Chicken necks 500g", null, 1L, new BigDecimal("4.99"), 500, null);

    when(categoryRepository.findById(1L)).thenReturn(Optional.of(category));
    when(productRepository.existsBySlug(anyString())).thenReturn(true);

    assertThatThrownBy(() -> productService.create(request))
        .isInstanceOf(ConflictException.class)
        .hasMessageContaining("slug already exists");

    verify(productRepository, never()).save(any());
    verify(inventoryRepository, never()).save(any());
  }

  @Test
  @DisplayName("create → throws ResourceNotFoundException when category not found")
  void create_throwsNotFound_whenCategoryMissing() {
    var request = new ProductRequest("Test product", null, 99L, new BigDecimal("9.99"), 200, null);

    when(categoryRepository.findById(99L)).thenReturn(Optional.empty());

    assertThatThrownBy(() -> productService.create(request))
        .isInstanceOf(ResourceNotFoundException.class)
        .hasMessageContaining("Category not found");
  }

  // ── deactivate ────────────────────────────────────────────────────
  @Test
  @DisplayName("deactivate → sets active to false")
  void deactivate_success() {
    when(productRepository.findById(1L)).thenReturn(Optional.of(product));
    when(productRepository.save(any())).thenReturn(product);

    productService.deactivate(1L);

    assertThat(product.getActive()).isFalse();
    verify(productRepository).save(product);
  }
}
