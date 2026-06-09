package com.barfstore.product.dto.response;

import java.time.Instant;

public record InventoryResponse(
    Long productId,
    Integer quantity,
    Integer reserved,
    Integer available,
    Integer lowStockThreshold,
    Instant updatedAt) {}
