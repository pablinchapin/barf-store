package com.barfstore.notification.consumer;

import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;

import com.barfstore.common.event.OrderCancelledEvent;
import com.barfstore.common.event.OrderPlacedEvent;
import com.barfstore.notification.service.NotificationService;
import java.math.BigDecimal;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class OrderEventConsumerTest {

  @Mock
  NotificationService notificationService;

  @InjectMocks
  OrderEventConsumer consumer;

  @Test
  @DisplayName("onOrderPlaced → delegates to notificationService")
  void onOrderPlaced_delegatesToService() {
    OrderPlacedEvent event = new OrderPlacedEvent(
        1L, 10L, new BigDecimal("50.00"), "STRIPE", "txn_123");

    consumer.onOrderPlaced(event);

    verify(notificationService).notifyOrderPlaced(event);
  }

  @Test
  @DisplayName("onOrderCancelled → delegates to notificationService")
  void onOrderCancelled_delegatesToService() {
    OrderCancelledEvent event = new OrderCancelledEvent(1L, 10L, "CONFIRMED");

    consumer.onOrderCancelled(event);

    verify(notificationService).notifyOrderCancelled(event);
  }

  @Test
  @DisplayName("onOrderPlaced → service failure is caught and does not propagate")
  void onOrderPlaced_serviceFailure_doesNotPropagate() {
    OrderPlacedEvent event = new OrderPlacedEvent(
        1L, 10L, new BigDecimal("50.00"), "STRIPE", "txn_123");

    doThrow(new RuntimeException("Unexpected error"))
        .when(notificationService).notifyOrderPlaced(event);

    // Should not throw — consumer must never crash the Kafka listener thread
    consumer.onOrderPlaced(event);

    verify(notificationService).notifyOrderPlaced(event);
  }

  @Test
  @DisplayName("onOrderCancelled → service failure is caught and does not propagate")
  void onOrderCancelled_serviceFailure_doesNotPropagate() {
    OrderCancelledEvent event = new OrderCancelledEvent(1L, 10L, "CONFIRMED");

    doThrow(new RuntimeException("Unexpected error"))
        .when(notificationService).notifyOrderCancelled(event);

    consumer.onOrderCancelled(event);

    verify(notificationService).notifyOrderCancelled(event);
  }

}
