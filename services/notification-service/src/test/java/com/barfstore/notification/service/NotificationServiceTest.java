package com.barfstore.notification.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.barfstore.common.event.OrderCancelledEvent;
import com.barfstore.common.event.OrderPlacedEvent;
import com.barfstore.notification.channel.NotificationChannel;
import com.barfstore.notification.dto.NotificationPayload;
import com.barfstore.notification.service.impl.NotificationServiceImpl;
import com.barfstore.notification.service.impl.TemplateRenderer;
import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class NotificationServiceTest {

  @Mock
  NotificationChannel emailChannel;

  @Mock
  TemplateRenderer templateRenderer;

  NotificationServiceImpl notificationService;

  @BeforeEach
  void setUp() {
    when(emailChannel.channelName()).thenReturn("EMAIL");

    // Stub renderer to return predictable strings — keeps tests focused on
    // dispatch behavior, not Freemarker template logic
    when(templateRenderer.render(eq("order-placed.ftl"), any()))
        .thenReturn("body: order placed STRIPE txn_123");
    when(templateRenderer.render(eq("order-cancelled.ftl"), any()))
        .thenReturn("body: order cancelled CONFIRMED");

    notificationService = new NotificationServiceImpl(
        List.of(emailChannel), templateRenderer);
  }

  @Test
  @DisplayName("notifyOrderPlaced → dispatches payload to all channels")
  void notifyOrderPlaced_dispatchesToChannels() {
    OrderPlacedEvent event = new OrderPlacedEvent(
        1L, 10L, new BigDecimal("50.00"), "STRIPE", "txn_123");

    notificationService.notifyOrderPlaced(event);

    ArgumentCaptor<NotificationPayload> captor =
        ArgumentCaptor.forClass(NotificationPayload.class);
    verify(emailChannel).send(captor.capture());

    NotificationPayload payload = captor.getValue();
    assertThat(payload.customerId()).isEqualTo(10L);
    assertThat(payload.subject()).contains("1");
    assertThat(payload.body()).contains("STRIPE");
    assertThat(payload.body()).contains("txn_123");
  }

  @Test
  @DisplayName("notifyOrderCancelled → dispatches payload with correct subject")
  void notifyOrderCancelled_dispatchesCorrectPayload() {
    OrderCancelledEvent event = new OrderCancelledEvent(1L, 10L, "CONFIRMED");

    notificationService.notifyOrderCancelled(event);

    ArgumentCaptor<NotificationPayload> captor =
        ArgumentCaptor.forClass(NotificationPayload.class);
    verify(emailChannel).send(captor.capture());

    NotificationPayload payload = captor.getValue();
    assertThat(payload.subject()).contains("cancelled");
    assertThat(payload.body()).contains("CONFIRMED");
  }

  @Test
  @DisplayName("dispatch → channel failure is isolated — other channels still invoked")
  void dispatch_channelFailure_doesNotPropagateToOtherChannels() {
    NotificationChannel smsChannel = mock(NotificationChannel.class);
    when(smsChannel.channelName()).thenReturn("SMS");
    doThrow(new RuntimeException("SMS gateway down")).when(smsChannel).send(any());

    notificationService = new NotificationServiceImpl(
        List.of(emailChannel, smsChannel), templateRenderer);

    OrderPlacedEvent event = new OrderPlacedEvent(
        1L, 10L, new BigDecimal("50.00"), "STRIPE", "txn_123");

    notificationService.notifyOrderPlaced(event);

    verify(emailChannel).send(any());
  }

  @Test
  @DisplayName("notifyOrderPlaced → no channels registered — logs warning gracefully")
  void notifyOrderPlaced_noChannels_doesNotThrow() {
    notificationService = new NotificationServiceImpl(
        List.of(), templateRenderer);

    OrderPlacedEvent event = new OrderPlacedEvent(
        1L, 10L, new BigDecimal("50.00"), "STRIPE", "txn_123");

    notificationService.notifyOrderPlaced(event);
    // no exception = pass
  }

}
