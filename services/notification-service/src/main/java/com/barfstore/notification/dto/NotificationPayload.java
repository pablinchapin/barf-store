package com.barfstore.notification.dto;

public record NotificationPayload(
    Long customerId,
    String recipientEmail,
    String subject,
    String body
) {

  public static NotificationPayload of(Long customerId,
      String recipientEmail,
      String subject,
      String body) {
    return new NotificationPayload(customerId, recipientEmail, subject, body);
  }

}
