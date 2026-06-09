package com.barfstore.customer.controller;

import com.barfstore.customer.dto.request.ChangePasswordRequest;
import com.barfstore.customer.dto.request.UpdateProfileRequest;
import com.barfstore.customer.dto.response.CustomerResponse;
import com.barfstore.customer.service.CustomerService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/me")
public class CustomerController {

  private final CustomerService customerService;

  @Autowired
  public CustomerController(CustomerService customerService) {
    this.customerService = customerService;
  }

  @GetMapping
  public ResponseEntity<CustomerResponse> getProfile(@AuthenticationPrincipal Long customerId) {
    return ResponseEntity.ok(customerService.getProfile(customerId));
  }

  @PutMapping
  public ResponseEntity<CustomerResponse> updateProfile(
      @AuthenticationPrincipal Long customerId,
      @Valid @RequestBody UpdateProfileRequest request) {
    return ResponseEntity.ok(customerService.updateProfile(customerId, request));
  }

  @PostMapping("/change-password")
  public ResponseEntity<Void> changePassword(
      @AuthenticationPrincipal Long customerId,
      @Valid @RequestBody ChangePasswordRequest request) {
    customerService.changePassword(customerId, request);
    return ResponseEntity.noContent().build();
  }



}
