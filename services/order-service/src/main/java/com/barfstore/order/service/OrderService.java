package com.barfstore.order.service;

import com.barfstore.common.dto.PageResponse;
import com.barfstore.order.dto.request.CheckoutRequest;
import com.barfstore.order.dto.response.OrderResponse;
import com.barfstore.order.model.OrderStatus;
import org.springframework.data.domain.Pageable;

public interface OrderService {

  OrderResponse checkout(Long customerId, CheckoutRequest request);
  OrderResponse findById(Long orderId, Long customerId);
  PageResponse<OrderResponse> findByCustomer(Long customerId, OrderStatus status, Pageable pageable);
  OrderResponse cancel(Long orderId, Long customerId);

}
