package com.barfstore.common.event;

import java.time.Instant;

public record OrderCancelledEvent(
    Long orderId,
    Long customerId,
    String previousStatus,
    Instant occurredAt
) {

  public OrderCancelledEvent(Long orderId, Long customerId, String previousStatus) {
    this(orderId, customerId, previousStatus, Instant.now());
  }

}
