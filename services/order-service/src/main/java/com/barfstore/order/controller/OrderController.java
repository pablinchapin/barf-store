package com.barfstore.order.controller;

import com.barfstore.common.dto.PageResponse;
import com.barfstore.order.dto.request.CheckoutRequest;
import com.barfstore.order.dto.response.OrderResponse;
import com.barfstore.order.model.OrderStatus;
import com.barfstore.order.service.OrderService;
import jakarta.validation.Valid;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/orders")
public class OrderController {

  private final OrderService orderService;

  public OrderController(OrderService orderService) {
    this.orderService = orderService;
  }

  @PostMapping("/checkout")
  public ResponseEntity<OrderResponse> checkout(
      @RequestHeader("X-User-Id") Long customerId,
      @Valid @RequestBody CheckoutRequest request) {
    return ResponseEntity.status(HttpStatus.CREATED)
        .body(orderService.checkout(customerId, request));
  }

  @GetMapping("/{orderId}")
  public ResponseEntity<OrderResponse> findById(
      @RequestHeader("X-User-Id") Long customerId,
      @PathVariable Long orderId) {
    return ResponseEntity.ok(orderService.findById(orderId, customerId));
  }

  @GetMapping
  public ResponseEntity<PageResponse<OrderResponse>> findAll(
      @RequestHeader("X-User-Id") Long customerId,
      @RequestParam(required = false) OrderStatus status,
      @RequestParam(defaultValue = "0") int page,
      @RequestParam(defaultValue = "10") int size) {
    PageRequest pageable = PageRequest.of(page, size, Sort.by("createdAt").descending());
    return ResponseEntity.ok(orderService.findByCustomer(customerId, status, pageable));
  }

  @PatchMapping("/{orderId}/cancel")
  public ResponseEntity<OrderResponse> cancel(
      @RequestHeader("X-User-Id") Long customerId,
      @PathVariable Long orderId) {
    return ResponseEntity.ok(orderService.cancel(orderId, customerId));
  }

}
