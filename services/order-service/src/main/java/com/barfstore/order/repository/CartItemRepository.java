package com.barfstore.order.repository;

import com.barfstore.order.model.CartItem;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CartItemRepository extends JpaRepository<CartItem, Long> {

  Optional<CartItem> findByCartIdAndProductId(Long cartId, Long productId);
  void deleteByCartIdAndProductId(Long cartId, Long productId);

}
