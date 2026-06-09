package com.barfstore.order.dto.response;

import com.barfstore.order.model.OrderStatus;
import com.barfstore.order.model.PaymentMethod;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public record OrderResponse(
    Long id,
    Long customerId,
    OrderStatus status,
    PaymentMethod paymentMethod,
    BigDecimal totalAmount,
    String notes,
    List<OrderItemResponse> items,
    Instant createdAt,
    Instant updatedAt
) { }
