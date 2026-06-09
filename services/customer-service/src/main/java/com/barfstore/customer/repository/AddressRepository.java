package com.barfstore.customer.repository;

import com.barfstore.customer.model.Address;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface AddressRepository extends JpaRepository<Address, Long> {

  List<Address> findByCustomerId(Long customerId);
  Optional<Address> findByIdAndCustomerId(Long id, Long customerId);

  @Modifying
  @Query("UPDATE Address addr SET addr.isDefault = false WHERE addr.customer.id = :customerId")
  void clearDefaultByCustomerId(@Param("customerId") Long customerId);

}
