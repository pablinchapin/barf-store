package com.barfstore.common.event;

import java.math.BigDecimal;
import java.time.Instant;

public record OrderPlacedEvent(
    Long orderId,
    Long customerId,
    BigDecimal totalAmount,
    String paymentMethod,
    String transactionId,
    Instant occurredAt
) {

  public OrderPlacedEvent(Long orderId, Long customerId, BigDecimal totalAmount,
      String paymentMethod, String transactionId) {
    this(orderId, customerId, totalAmount, paymentMethod, transactionId, Instant.now());
  }

}
