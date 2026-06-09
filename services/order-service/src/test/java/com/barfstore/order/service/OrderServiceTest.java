package com.barfstore.order.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.barfstore.common.exception.ConflictException;
import com.barfstore.common.exception.ResourceNotFoundException;
import com.barfstore.order.client.ProductClient;
import com.barfstore.order.dto.request.CheckoutRequest;
import com.barfstore.order.dto.response.ProductStockResponse;
import com.barfstore.order.model.Cart;
import com.barfstore.order.model.CartItem;
import com.barfstore.order.model.Order;
import com.barfstore.order.model.OrderStatus;
import com.barfstore.order.model.PaymentMethod;
import com.barfstore.order.payment.PaymentProcessor;
import com.barfstore.order.payment.PaymentResult;
import com.barfstore.order.repository.CartRepository;
import com.barfstore.order.repository.OrderRepository;
import com.barfstore.order.service.impl.OrderServiceImpl;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.kafka.core.KafkaTemplate;

@ExtendWith(MockitoExtension.class)
class OrderServiceTest {

  @Mock
  OrderRepository orderRepository;
  @Mock
  CartRepository cartRepository;
  @Mock CartService cartService;
  @Mock
  ProductClient productClient;
  @Mock
  KafkaTemplate<String, Object> kafkaTemplate;
  @Mock
  PaymentProcessor stripeProcessor;

  OrderServiceImpl orderService;

  private Cart cart;
  private CartItem cartItem;

  @BeforeEach
  void setUp() {
    cartItem = CartItem.builder()
        .id(1L).productId(1L)
        .quantity(2).unitPrice(new BigDecimal("25.00"))
        .build();

    cart = Cart.builder()
        .id(1L).customerId(10L)
        .items(new ArrayList<>(List.of(cartItem)))
        .build();

    when(stripeProcessor.supportedMethod()).thenReturn(PaymentMethod.STRIPE);

    orderService = new OrderServiceImpl(
        orderRepository, cartRepository, cartService,
        productClient, kafkaTemplate, List.of(stripeProcessor));
  }

  @Test
  @DisplayName("checkout → creates order and clears cart on success")
  void checkout_success_createsOrder() {
    ProductStockResponse product =
        new ProductStockResponse(1L, "Chicken Raw", new BigDecimal("25.00"), 100, true);

    Order savedOrder = Order.builder()
        .id(1L).customerId(10L).status(OrderStatus.CONFIRMED)
        .paymentMethod(PaymentMethod.STRIPE)
        .totalAmount(new BigDecimal("50.00"))
        .items(new ArrayList<>())
        .build();

    when(cartRepository.findByCustomerIdWithItems(10L)).thenReturn(Optional.of(cart));
    when(productClient.getProduct(1L)).thenReturn(product);
    when(stripeProcessor.process(any())).thenReturn(PaymentResult.success("txn_123"));
    when(orderRepository.save(any())).thenReturn(savedOrder);

    var response = orderService.checkout(10L, new CheckoutRequest(PaymentMethod.STRIPE, null));

    assertThat(response).isNotNull();
    assertThat(response.status()).isEqualTo(OrderStatus.CONFIRMED);
    verify(cartService).clearCart(10L);
    verify(kafkaTemplate).send(eq("order.placed"), any(), any());
  }

  @Test
  @DisplayName("checkout → throws ConflictException when cart is empty")
  void checkout_emptyCart_throws() {
    cart.getItems().clear();
    when(cartRepository.findByCustomerIdWithItems(10L)).thenReturn(Optional.of(cart));

    assertThatThrownBy(() -> orderService.checkout(10L,
        new CheckoutRequest(PaymentMethod.STRIPE, null)))
        .isInstanceOf(ConflictException.class)
        .hasMessageContaining("empty cart");
  }

  @Test
  @DisplayName("cancel → throws ConflictException when order already shipped")
  void cancel_shippedOrder_throws() {
    Order shipped = Order.builder()
        .id(1L).customerId(10L).status(OrderStatus.SHIPPED)
        .items(new ArrayList<>()).build();

    when(orderRepository.findByIdWithItems(1L)).thenReturn(Optional.of(shipped));

    assertThatThrownBy(() -> orderService.cancel(1L, 10L))
        .isInstanceOf(ConflictException.class)
        .hasMessageContaining("SHIPPED");
  }

  @Test
  @DisplayName("findById → throws ResourceNotFoundException when order not found")
  void findById_notFound_throws() {
    when(orderRepository.findByIdWithItems(99L)).thenReturn(Optional.empty());

    assertThatThrownBy(() -> orderService.findById(99L, 10L))
        .isInstanceOf(ResourceNotFoundException.class)
        .hasMessageContaining("99");
  }

}
