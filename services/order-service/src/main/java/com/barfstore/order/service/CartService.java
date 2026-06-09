package com.barfstore.order.service;

import com.barfstore.order.dto.request.AddCartItemRequest;
import com.barfstore.order.dto.request.UpdateCartItemRequest;
import com.barfstore.order.dto.response.CartResponse;

public interface CartService {

  CartResponse getCart(Long customerId);
  CartResponse addItem(Long customerId, AddCartItemRequest request);
  CartResponse updateItem(Long customerId, Long productId, UpdateCartItemRequest request);
  CartResponse removeItem(Long customerId, Long productId);
  void clearCart(Long customerId);

}
