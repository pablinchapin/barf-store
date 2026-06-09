package com.barfstore.notification.service;

import com.barfstore.common.event.OrderCancelledEvent;
import com.barfstore.common.event.OrderPlacedEvent;

public interface NotificationService {

  void notifyOrderPlaced(OrderPlacedEvent event);
  void notifyOrderCancelled(OrderCancelledEvent event);

}
