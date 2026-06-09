package com.barfstore.product.dto.response;

import java.time.Instant;

public record CategoryResponse(
    Long id,
    String name,
    String slug,
    AnimalTypeResponse animalType,
    String description,
    Boolean active,
    Instant createdAt) {}
