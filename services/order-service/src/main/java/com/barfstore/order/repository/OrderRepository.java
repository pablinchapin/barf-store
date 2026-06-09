package com.barfstore.order.repository;

import com.barfstore.order.model.Order;
import com.barfstore.order.model.OrderStatus;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface OrderRepository extends JpaRepository<Order, Long> {

  Page<Order> findByCustomerId(Long customerId, Pageable pageable);
  Page<Order> findByCustomerIdAndStatus(Long customerId, OrderStatus status, Pageable pageable);
  @Query("SELECT o FROM Order o LEFT JOIN FETCH o.items WHERE o.id = :id")
  Optional<Order> findByIdWithItems(@Param("id") Long id);

}
