package com.barfstore.product.dto.response;

import java.math.BigDecimal;
import java.time.Instant;

public record ProductResponse(
    Long id,
    String name,
    String slug,
    String description,
    CategoryResponse category,
    BigDecimal price,
    Integer weightGrams,
    String imageUrl,
    Boolean active,
    Instant createdAt,
    Instant updatedAt) {}
