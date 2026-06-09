package com.barfstore.product.repository;

import com.barfstore.product.model.Inventory;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface InventoryRepository extends JpaRepository<Inventory, Long> {

  Optional<Inventory> findByProductId(Long productId);

  // Custom: atomic delta update — avoids read-then-write race condition.
  // Returns 1 if update succeeded, 0 if it would have resulted in negative stock.
  @Modifying
  @Query(
      """
            UPDATE Inventory i
            SET i.quantity = i.quantity + :delta
            WHERE i.product.id = :productId
            AND (i.quantity + :delta) >= 0
            """)
  int applyDelta(@Param("productId") Long productId, @Param("delta") int delta);
}
