package com.barfstore.product.service;

import com.barfstore.product.dto.request.InventoryUpdateRequest;
import com.barfstore.product.dto.response.InventoryResponse;

public interface InventoryService {

  InventoryResponse findByProductId(Long productId);

  InventoryResponse applyDelta(Long productId, InventoryUpdateRequest request);
}
