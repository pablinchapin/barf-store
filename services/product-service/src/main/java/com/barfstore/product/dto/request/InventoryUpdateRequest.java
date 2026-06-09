package com.barfstore.product.dto.request;

import jakarta.validation.constraints.NotNull;

public record InventoryUpdateRequest(
    @NotNull Integer delta // positive = add stock, negative = subtract
    ) {}
