package com.barfstore.order.service.impl;

import com.barfstore.common.dto.PageResponse;
import com.barfstore.common.event.OrderCancelledEvent;
import com.barfstore.common.event.OrderPlacedEvent;
import com.barfstore.common.exception.ConflictException;
import com.barfstore.common.exception.InsufficientStockException;
import com.barfstore.common.exception.ResourceNotFoundException;
import com.barfstore.order.client.ProductClient;
import com.barfstore.order.dto.request.CheckoutRequest;
import com.barfstore.order.dto.response.OrderResponse;
import com.barfstore.order.dto.response.ProductStockResponse;

import com.barfstore.order.model.Cart;
import com.barfstore.order.model.Order;
import com.barfstore.order.model.OrderItem;
import com.barfstore.order.model.OrderStatus;
import com.barfstore.order.model.PaymentMethod;
import com.barfstore.order.payment.PaymentProcessor;
import com.barfstore.order.payment.PaymentRequest;
import com.barfstore.order.payment.PaymentResult;
import com.barfstore.order.repository.CartRepository;
import com.barfstore.order.repository.OrderRepository;
import com.barfstore.order.service.CartService;
import com.barfstore.order.service.OrderService;
import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Pageable;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class OrderServiceImpl implements OrderService {

  private static final Logger log = LoggerFactory.getLogger(OrderServiceImpl.class);

  private static final String TOPIC_ORDER_PLACED    = "order.placed";
  private static final String TOPIC_ORDER_CANCELLED = "order.cancelled";

  private final OrderRepository orderRepository;
  private final CartRepository cartRepository;
  private final CartService cartService;
  private final ProductClient productClient;
  private final KafkaTemplate<String, Object> kafkaTemplate;
  private final Map<PaymentMethod, PaymentProcessor> paymentProcessors;

  public OrderServiceImpl(OrderRepository orderRepository,
      CartRepository cartRepository,
      CartService cartService,
      ProductClient productClient,
      KafkaTemplate<String, Object> kafkaTemplate,
      List<PaymentProcessor> processors) {
    this.orderRepository = orderRepository;
    this.cartRepository = cartRepository;
    this.cartService = cartService;
    this.productClient = productClient;
    this.kafkaTemplate = kafkaTemplate;
    // Build strategy map from all PaymentProcessor beans
    this.paymentProcessors = processors.stream()
        .collect(Collectors.toMap(PaymentProcessor::supportedMethod, Function.identity()));
  }

  @Override
  @Transactional
  public OrderResponse checkout(Long customerId, CheckoutRequest request) {
    Cart cart = cartRepository.findByCustomerIdWithItems(customerId)
        .orElseThrow(() -> new ResourceNotFoundException(
            "Cart not found for customer {}", customerId));

    if (cart.getItems().isEmpty()) {
      throw new ConflictException("Cannot checkout with an empty cart");
    }

    // Validate stock and build order items
    List<OrderItem> orderItems = cart.getItems().stream().map(cartItem -> {
      ProductStockResponse product = productClient.getProduct(cartItem.getProductId());

      if (product.stockQuantity() < cartItem.getQuantity()) {
        throw new InsufficientStockException(
            "Insufficient stock for product {}: requested {}, available {}",
            cartItem.getProductId(), cartItem.getQuantity(), product.stockQuantity());
      }

      BigDecimal subtotal = cartItem.getUnitPrice()
          .multiply(BigDecimal.valueOf(cartItem.getQuantity()));

      return OrderItem.builder()
          .productId(cartItem.getProductId())
          .productName(product.name())
          .quantity(cartItem.getQuantity())
          .unitPrice(cartItem.getUnitPrice())
          .subtotal(subtotal)
          .build();
    }).toList();

    BigDecimal totalAmount = orderItems.stream()
        .map(OrderItem::getSubtotal)
        .reduce(BigDecimal.ZERO, BigDecimal::add);

    // Process payment
    PaymentProcessor processor = paymentProcessors.get(request.paymentMethod());
    if (processor == null) {
      throw new ConflictException("Unsupported payment method: {}", request.paymentMethod());
    }

    PaymentResult result = processor.process(new PaymentRequest(
        null, customerId, totalAmount, request.paymentMethod(), "USD"));

    if (!result.success()) {
      throw new ConflictException("Payment failed: {}", result.errorMessage());
    }

    // Persist order
    Order order = Order.builder()
        .customerId(customerId)
        .status(OrderStatus.CONFIRMED)
        .paymentMethod(request.paymentMethod())
        .totalAmount(totalAmount)
        .notes(request.notes())
        .build();

    orderItems.forEach(item -> {
      item.setOrder(order);
      order.getItems().add(item);
    });

    Order saved = orderRepository.save(order);

    // Clear cart
    cartService.clearCart(customerId);

    // Emit Kafka event
    kafkaTemplate.send(TOPIC_ORDER_PLACED, String.valueOf(saved.getId()),
        new OrderPlacedEvent(saved.getId(), customerId, totalAmount,
            request.paymentMethod().name(), result.transactionId()));

    log.info("Order {} placed for customer {}", saved.getId(), customerId);
    return OrderMapper.toOrderResponse(saved);
  }

  @Override
  @Transactional(readOnly = true)
  public OrderResponse findById(Long orderId, Long customerId) {
    Order order = orderRepository.findByIdWithItems(orderId)
        .orElseThrow(() -> new ResourceNotFoundException("Order not found with id: {}", orderId));

    if (!order.getCustomerId().equals(customerId)) {
      throw new ResourceNotFoundException("Order not found with id: {}", orderId);
    }

    return OrderMapper.toOrderResponse(order);
  }

  @Override
  @Transactional(readOnly = true)
  public PageResponse<OrderResponse> findByCustomer(Long customerId, OrderStatus status, Pageable pageable) {
    var page = status != null
        ? orderRepository.findByCustomerIdAndStatus(customerId, status, pageable)
        : orderRepository.findByCustomerId(customerId, pageable);

    return PageResponse.from(page, OrderMapper::toOrderResponse);
  }

  @Override
  @Transactional
  public OrderResponse cancel(Long orderId, Long customerId) {
    Order order = orderRepository.findByIdWithItems(orderId)
        .orElseThrow(() -> new ResourceNotFoundException("Order not found with id: {}", orderId));

    if (!order.getCustomerId().equals(customerId)) {
      throw new ResourceNotFoundException("Order not found with id: {}", orderId);
    }

    if (order.getStatus() != OrderStatus.PENDING && order.getStatus() != OrderStatus.CONFIRMED) {
      throw new ConflictException("Order {} cannot be cancelled in status {}",
          orderId, order.getStatus());
    }

    order.setStatus(OrderStatus.CANCELLED);
    Order saved = orderRepository.save(order);

    kafkaTemplate.send(TOPIC_ORDER_CANCELLED, String.valueOf(saved.getId()),
        new OrderCancelledEvent(saved.getId(), customerId, order.getStatus().name()));

    log.info("Order {} cancelled for customer {}", saved.getId(), customerId);
    return OrderMapper.toOrderResponse(saved);
  }

}
