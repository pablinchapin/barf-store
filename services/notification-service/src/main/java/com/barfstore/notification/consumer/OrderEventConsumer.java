package com.barfstore.notification.consumer;

import com.barfstore.common.event.OrderCancelledEvent;
import com.barfstore.common.event.OrderPlacedEvent;
import com.barfstore.notification.service.NotificationService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
public class OrderEventConsumer {

  private static final Logger log = LoggerFactory.getLogger(OrderEventConsumer.class);

  private final NotificationService notificationService;

  public OrderEventConsumer(NotificationService notificationService) {
    this.notificationService = notificationService;
  }

  @KafkaListener(
      topics = "order.placed",
      groupId = "${spring.kafka.consumer.group-id}",
      containerFactory = "orderPlacedListenerFactory"
  )
  public void onOrderPlaced(OrderPlacedEvent event) {
    log.info("Received OrderPlacedEvent — orderId: {}", event.orderId());
    try {
      notificationService.notifyOrderPlaced(event);
    } catch (Exception ex) {
      log.error("Failed to process OrderPlacedEvent for order {} — reason: {}",
          event.orderId(), ex.getMessage(), ex);
    }
  }

  @KafkaListener(
      topics = "order.cancelled",
      groupId = "${spring.kafka.consumer.group-id}",
      containerFactory = "orderCancelledListenerFactory"
  )
  public void onOrderCancelled(OrderCancelledEvent event) {
    log.info("Received OrderCancelledEvent — orderId: {}", event.orderId());
    try {
      notificationService.notifyOrderCancelled(event);
    } catch (Exception ex) {
      log.error("Failed to process OrderCancelledEvent for order {} — reason: {}",
          event.orderId(), ex.getMessage(), ex);
    }
  }

}
