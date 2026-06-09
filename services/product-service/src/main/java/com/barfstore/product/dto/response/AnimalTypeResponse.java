package com.barfstore.product.dto.response;

import java.time.Instant;

public record AnimalTypeResponse(
    Long id, String name, String slug, Boolean active, Instant createdAt) {}
