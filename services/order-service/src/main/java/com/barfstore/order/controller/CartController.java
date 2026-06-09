package com.barfstore.order.controller;

import com.barfstore.order.dto.request.AddCartItemRequest;
import com.barfstore.order.dto.request.UpdateCartItemRequest;
import com.barfstore.order.dto.response.CartResponse;
import com.barfstore.order.service.CartService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/cart")
public class CartController {

  private final CartService cartService;

  public CartController(CartService cartService) {
    this.cartService = cartService;
  }

  @GetMapping
  public ResponseEntity<CartResponse> getCart(
      @RequestHeader("X-User-Id") Long customerId) {
    return ResponseEntity.ok(cartService.getCart(customerId));
  }

  @PostMapping("/items")
  public ResponseEntity<CartResponse> addItem(
      @RequestHeader("X-User-Id") Long customerId,
      @Valid @RequestBody AddCartItemRequest request) {
    return ResponseEntity.ok(cartService.addItem(customerId, request));
  }

  @PutMapping("/items/{productId}")
  public ResponseEntity<CartResponse> updateItem(
      @RequestHeader("X-User-Id") Long customerId,
      @PathVariable Long productId,
      @Valid @RequestBody UpdateCartItemRequest request) {
    return ResponseEntity.ok(cartService.updateItem(customerId, productId, request));
  }

  @DeleteMapping("/items/{productId}")
  public ResponseEntity<CartResponse> removeItem(
      @RequestHeader("X-User-Id") Long customerId,
      @PathVariable Long productId) {
    return ResponseEntity.ok(cartService.removeItem(customerId, productId));
  }

  @DeleteMapping
  public ResponseEntity<Void> clearCart(
      @RequestHeader("X-User-Id") Long customerId) {
    cartService.clearCart(customerId);
    return ResponseEntity.noContent().build();
  }

}
