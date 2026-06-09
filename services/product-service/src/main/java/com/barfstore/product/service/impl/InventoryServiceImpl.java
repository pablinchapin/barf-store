package com.barfstore.product.service.impl;

import com.barfstore.common.exception.InsufficientStockException;
import com.barfstore.common.exception.ResourceNotFoundException;
import com.barfstore.product.dto.request.InventoryUpdateRequest;
import com.barfstore.product.dto.response.InventoryResponse;
import com.barfstore.product.repository.InventoryRepository;
import com.barfstore.product.service.InventoryService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class InventoryServiceImpl implements InventoryService {

  private final InventoryRepository inventoryRepository;

  public InventoryServiceImpl(InventoryRepository inventoryRepository) {
    this.inventoryRepository = inventoryRepository;
  }

  @Override
  @Transactional(readOnly = true)
  public InventoryResponse findByProductId(Long productId) {
    return inventoryRepository
        .findByProductId(productId)
        .map(ProductMapper::toResponse)
        .orElseThrow(
            () -> new ResourceNotFoundException("Inventory not found for product: {}", productId));
  }

  @Override
  @Transactional
  public InventoryResponse applyDelta(Long productId, InventoryUpdateRequest request) {
    // applyDelta returns 0 if the update would result in negative stock
    int updated = inventoryRepository.applyDelta(productId, request.delta());

    if (updated == 0) {
      throw new InsufficientStockException("Insufficient stock for product: {}", productId);
    }

    return inventoryRepository
        .findByProductId(productId)
        .map(ProductMapper::toResponse)
        .orElseThrow(
            () -> new ResourceNotFoundException("Inventory not found for product: {}", productId));
  }
}
