package com.barfstore.product.dto.response;

import java.math.BigDecimal;

public record ProductStockResponse(
    Long id,
    String name,
    BigDecimal price,
    Integer stockQuantity,
    boolean active
) { }
