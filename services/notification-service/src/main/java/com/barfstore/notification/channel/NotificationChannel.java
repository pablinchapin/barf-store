package com.barfstore.notification.channel;

import com.barfstore.notification.dto.NotificationPayload;

public interface NotificationChannel {

  void send(NotificationPayload payload);
  String channelName();

}
