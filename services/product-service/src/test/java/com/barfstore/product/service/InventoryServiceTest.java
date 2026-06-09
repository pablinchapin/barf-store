package com.barfstore.product.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.barfstore.common.exception.InsufficientStockException;
import com.barfstore.common.exception.ResourceNotFoundException;
import com.barfstore.product.dto.request.InventoryUpdateRequest;
import com.barfstore.product.dto.response.InventoryResponse;
import com.barfstore.product.model.Inventory;
import com.barfstore.product.model.Product;
import com.barfstore.product.repository.InventoryRepository;
import com.barfstore.product.service.impl.InventoryServiceImpl;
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
@DisplayName("InventoryService — Unit Tests")
class InventoryServiceTest {

  @Mock private InventoryRepository inventoryRepository;

  @InjectMocks private InventoryServiceImpl inventoryService;

  private Product product;
  private Inventory inventory;

  @BeforeEach
  void setUp() {
    product = Product.builder().name("Chicken necks 500g").build();
    ReflectionTestUtils.setField(product, "id", 1L);

    inventory =
        Inventory.builder().product(product).quantity(10).reserved(2).lowStockThreshold(5).build();
    ReflectionTestUtils.setField(inventory, "id", 1L);
  }

  // ── findByProductId ───────────────────────────────────────────────
  @Test
  @DisplayName("findByProductId → returns inventory when found")
  void findByProductId_success() {
    when(inventoryRepository.findByProductId(1L)).thenReturn(Optional.of(inventory));

    InventoryResponse result = inventoryService.findByProductId(1L);

    assertThat(result.productId()).isEqualTo(1L);
    assertThat(result.quantity()).isEqualTo(10);
    assertThat(result.reserved()).isEqualTo(2);
    assertThat(result.available()).isEqualTo(8); // quantity - reserved
  }

  @Test
  @DisplayName("findByProductId → throws ResourceNotFoundException when not found")
  void findByProductId_notFound_throws() {
    when(inventoryRepository.findByProductId(99L)).thenReturn(Optional.empty());

    assertThatThrownBy(() -> inventoryService.findByProductId(99L))
        .isInstanceOf(ResourceNotFoundException.class)
        .hasMessageContaining("99");
  }

  // ── applyDelta ────────────────────────────────────────────────────
  @Test
  @DisplayName("applyDelta positive → adds stock successfully")
  void applyDelta_addStock_success() {
    when(inventoryRepository.applyDelta(1L, 5)).thenReturn(1);
    when(inventoryRepository.findByProductId(1L)).thenReturn(Optional.of(inventory));

    InventoryResponse result = inventoryService.applyDelta(1L, new InventoryUpdateRequest(5));

    assertThat(result.quantity()).isEqualTo(10);
    verify(inventoryRepository).applyDelta(1L, 5);
  }

  @Test
  @DisplayName("applyDelta negative → subtracts stock successfully")
  void applyDelta_subtractStock_success() {
    when(inventoryRepository.applyDelta(1L, -3)).thenReturn(1);
    when(inventoryRepository.findByProductId(1L)).thenReturn(Optional.of(inventory));

    InventoryResponse result = inventoryService.applyDelta(1L, new InventoryUpdateRequest(-3));

    assertThat(result).isNotNull();
    verify(inventoryRepository).applyDelta(1L, -3);
  }

  @Test
  @DisplayName("applyDelta → throws InsufficientStockException when stock would go negative")
  void applyDelta_insufficientStock_throws() {
    // applyDelta returns 0 when update would result in negative stock
    when(inventoryRepository.applyDelta(1L, -100)).thenReturn(0);

    assertThatThrownBy(() -> inventoryService.applyDelta(1L, new InventoryUpdateRequest(-100)))
        .isInstanceOf(InsufficientStockException.class)
        .hasMessageContaining("Insufficient stock");

    // Should not attempt to read inventory after failed update
    verify(inventoryRepository, never()).findByProductId(anyLong());
  }

  @Test
  @DisplayName("applyDelta → throws ResourceNotFoundException when product has no inventory")
  void applyDelta_noInventoryRecord_throws() {
    when(inventoryRepository.applyDelta(anyLong(), anyInt())).thenReturn(1);
    when(inventoryRepository.findByProductId(99L)).thenReturn(Optional.empty());

    assertThatThrownBy(() -> inventoryService.applyDelta(99L, new InventoryUpdateRequest(1)))
        .isInstanceOf(ResourceNotFoundException.class);
  }
}
