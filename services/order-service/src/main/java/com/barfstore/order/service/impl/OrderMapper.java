package com.barfstore.order.service.impl;

import com.barfstore.order.dto.response.CartItemResponse;
import com.barfstore.order.dto.response.CartResponse;
import com.barfstore.order.dto.response.OrderItemResponse;
import com.barfstore.order.dto.response.OrderResponse;
import com.barfstore.order.model.Cart;
import com.barfstore.order.model.CartItem;
import com.barfstore.order.model.Order;
import com.barfstore.order.model.OrderItem;
import java.math.BigDecimal;
import java.util.List;

public class OrderMapper {

  private OrderMapper() {}

  public static CartItemResponse toCartItemResponse(CartItem item) {
    return new CartItemResponse(
        item.getId(),
        item.getProductId(),
        item.getQuantity(),
        item.getUnitPrice(),
        item.getUnitPrice().multiply(BigDecimal.valueOf(item.getQuantity()))
    );
  }

  public static CartResponse toCartResponse(Cart cart) {
    List<CartItemResponse> items = cart.getItems().stream()
        .map(OrderMapper::toCartItemResponse)
        .toList();

    BigDecimal total = items.stream()
        .map(CartItemResponse::subtotal)
        .reduce(BigDecimal.ZERO, BigDecimal::add);

    return new CartResponse(
        cart.getId(),
        cart.getCustomerId(),
        items,
        total,
        cart.getUpdatedAt()
    );
  }

  public static OrderItemResponse toOrderItemResponse(OrderItem item) {
    return new OrderItemResponse(
        item.getId(),
        item.getProductId(),
        item.getProductName(),
        item.getQuantity(),
        item.getUnitPrice(),
        item.getSubtotal()
    );
  }

  public static OrderResponse toOrderResponse(Order order) {
    List<OrderItemResponse> items = order.getItems().stream()
        .map(OrderMapper::toOrderItemResponse)
        .toList();

    return new OrderResponse(
        order.getId(),
        order.getCustomerId(),
        order.getStatus(),
        order.getPaymentMethod(),
        order.getTotalAmount(),
        order.getNotes(),
        items,
        order.getCreatedAt(),
        order.getUpdatedAt()
    );
  }

}
