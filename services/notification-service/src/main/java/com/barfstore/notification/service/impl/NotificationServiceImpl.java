package com.barfstore.notification.service.impl;

import com.barfstore.common.event.OrderCancelledEvent;
import com.barfstore.common.event.OrderPlacedEvent;
import com.barfstore.notification.channel.NotificationChannel;
import com.barfstore.notification.dto.NotificationPayload;
import com.barfstore.notification.service.NotificationService;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

@Service
public class NotificationServiceImpl implements NotificationService {

  private static final Logger log = LoggerFactory.getLogger(NotificationServiceImpl.class);

  private final Map<String, NotificationChannel> channels;
  private final TemplateRenderer templateRenderer;

  public NotificationServiceImpl(List<NotificationChannel> channels,
      TemplateRenderer templateRenderer) {
    this.channels = channels.stream()
        .collect(Collectors.toMap(NotificationChannel::channelName, Function.identity()));
    this.templateRenderer = templateRenderer;
  }

  @Override
  public void notifyOrderPlaced(OrderPlacedEvent event) {
    log.info("Processing OrderPlacedEvent for order {} customer {}",
        event.orderId(), event.customerId());

    // TODO: fetch customer email from customer-service via Feign
    // For now using a placeholder — wire real lookup when api-gateway is ready
    String recipientEmail = resolveCustomerEmail(event.customerId());

    NotificationPayload payload = NotificationPayload.of(
        event.customerId(),
        recipientEmail,
        "Your BARF Store order #" + event.orderId() + " is confirmed!",
        buildOrderPlacedBody(event)
    );

    dispatch(payload);
  }

  @Override
  public void notifyOrderCancelled(OrderCancelledEvent event) {
    log.info("Processing OrderCancelledEvent for order {} customer {}",
        event.orderId(), event.customerId());

    String recipientEmail = resolveCustomerEmail(event.customerId());

    NotificationPayload payload = NotificationPayload.of(
        event.customerId(),
        recipientEmail,
        "Your BARF Store order #" + event.orderId() + " has been cancelled",
        buildOrderCancelledBody(event)
    );

    dispatch(payload);
  }

  // ── private helpers ───────────────────────────────────────

  private void dispatch(NotificationPayload payload) {
    if (channels.isEmpty()) {
      log.warn("No notification channels registered — payload dropped for customer {}",
          payload.customerId());
      return;
    }
    channels.values().forEach(channel -> {
      try {
        channel.send(payload);
      } catch (Exception ex) {
        log.error("Channel {} failed for customer {} — reason: {}",
            channel.channelName(), payload.customerId(), ex.getMessage(), ex);
      }
    });
  }

  /*
  private String buildOrderPlacedBody(OrderPlacedEvent event) {
    return """
                Hello,

                Your order #%d has been confirmed successfully.

                Total amount : %s USD
                Payment      : %s
                Transaction  : %s

                Your fresh BARF meals are being prepared!

                — The BARF Store Team
                """.formatted(
        event.orderId(),
        event.totalAmount(),
        event.paymentMethod(),
        event.transactionId()
    );
  }


  private String buildOrderCancelledBody(OrderCancelledEvent event) {
    return """
                Hello,

                Your order #%d has been cancelled.

                Previous status : %s

                If you did not request this cancellation, please contact our support team.

                — The BARF Store Team
                """.formatted(
        event.orderId(),
        event.previousStatus()
    );
  }

   */

  private String buildOrderPlacedBody(OrderPlacedEvent event) {
    Map<String, Object> model = new HashMap<>();
    model.put("orderId", event.orderId());
    model.put("totalAmount", event.totalAmount());
    model.put("paymentMethod", event.paymentMethod());
    model.put("transactionId", event.transactionId());
    return templateRenderer.render("order-placed.ftl", model);
  }

  private String buildOrderCancelledBody(OrderCancelledEvent event) {
    Map<String, Object> model = new HashMap<>();
    model.put("orderId", event.orderId());
    model.put("previousStatus", event.previousStatus());
    return templateRenderer.render("order-cancelled.ftl", model);
  }

  private String resolveCustomerEmail(Long customerId) {
    // TODO: replace with Feign call to customer-service once api-gateway is in place
    // CustomerClient.getCustomerEmail(customerId)
    log.warn("Customer email resolution is stubbed — customerId: {}", customerId);
    return "customer+" + customerId + "@barfstore.com";
  }

}
