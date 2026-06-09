package com.barfstore.product.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import java.math.BigDecimal;

public record ProductRequest(
    @NotBlank String name,
    String description,
    @NotNull Long categoryId,
    @NotNull @Positive BigDecimal price,
    @NotNull @Positive Integer weightGrams,
    String imageUrl) {}
