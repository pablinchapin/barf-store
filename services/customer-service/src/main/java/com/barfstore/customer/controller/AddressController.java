package com.barfstore.customer.controller;

import com.barfstore.customer.dto.request.AddressRequest;
import com.barfstore.customer.dto.response.AddressResponse;
import com.barfstore.customer.service.AddressService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/me/addresses")
public class AddressController {

  private final AddressService addressService;

  @Autowired
  public AddressController(AddressService addressService) {
    this.addressService = addressService;
  }

  @GetMapping
  public ResponseEntity<List<AddressResponse>> getAddresses(
      @AuthenticationPrincipal Long customerId) {
    return ResponseEntity.ok(addressService.getAddresses(customerId));
  }

  @PostMapping
  public ResponseEntity<AddressResponse> addAddress(
      @AuthenticationPrincipal Long customerId,
      @Valid @RequestBody AddressRequest request) {
    return ResponseEntity.status(HttpStatus.CREATED)
        .body(addressService.addAddress(customerId, request));
  }

  @PutMapping("/{id}")
  public ResponseEntity<AddressResponse> updateAddress(
      @AuthenticationPrincipal Long customerId,
      @PathVariable Long id,
      @Valid @RequestBody AddressRequest request) {
    return ResponseEntity.ok(addressService.updateAddress(customerId, id, request));
  }

  @DeleteMapping("/{id}")
  public ResponseEntity<Void> deleteAddress(
      @AuthenticationPrincipal Long customerId,
      @PathVariable Long id) {
    addressService.deleteAddress(customerId, id);
    return ResponseEntity.noContent().build();
  }

  @PatchMapping("/{id}/default")
  public ResponseEntity<AddressResponse> setDefault(
      @AuthenticationPrincipal Long customerId,
      @PathVariable Long id) {
    return ResponseEntity.ok(addressService.setDefault(customerId, id));
  }

}
