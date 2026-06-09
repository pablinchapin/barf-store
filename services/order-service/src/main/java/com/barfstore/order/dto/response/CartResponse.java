package com.barfstore.order.dto.response;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public record CartResponse(
    Long id,
    Long customerId,
    List<CartItemResponse> items,
    BigDecimal total,
    Instant updatedAt
) { }
