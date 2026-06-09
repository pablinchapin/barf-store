package com.barfstore.order.dto.response;

import java.math.BigDecimal;

public record CartItemResponse(
    Long id,
    Long productId,
    Integer quantity,
    BigDecimal unitPrice,
    BigDecimal subtotal
) { }
