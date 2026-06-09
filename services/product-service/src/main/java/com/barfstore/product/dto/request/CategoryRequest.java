package com.barfstore.product.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record CategoryRequest(
    @NotBlank String name, @NotNull Long animalTypeId, String description) {}
