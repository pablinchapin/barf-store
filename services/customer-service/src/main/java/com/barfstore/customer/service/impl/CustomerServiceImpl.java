package com.barfstore.customer.service.impl;

import com.barfstore.common.exception.ResourceNotFoundException;
import com.barfstore.common.exception.UnauthorizedException;
import com.barfstore.common.formatter.ResourceMessages.CustomerNotFound;
import com.barfstore.common.formatter.ResourceMessages.UnauthorizedIncorrectPassword;
import com.barfstore.customer.dto.request.ChangePasswordRequest;
import com.barfstore.customer.dto.request.UpdateProfileRequest;
import com.barfstore.customer.dto.response.CustomerResponse;
import com.barfstore.customer.model.Customer;
import com.barfstore.customer.repository.CustomerRepository;
import com.barfstore.customer.repository.RefreshTokenRepository;
import com.barfstore.customer.service.CustomerService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class CustomerServiceImpl implements CustomerService {

  private final CustomerRepository customerRepository;
  private final RefreshTokenRepository refreshTokenRepository;
  private final PasswordEncoder passwordEncoder;

  @Override
  @Transactional(readOnly = true)
  public CustomerResponse getProfile(Long customerId) {
    return toResponse(findById(customerId));
  }

  @Override
  @Transactional
  public CustomerResponse updateProfile(Long customerId, UpdateProfileRequest request) {
    Customer customer = findById(customerId);

    // Only update fields that were actually provided
    if (request.firstName() != null) customer.setFirstName(request.firstName());
    if (request.lastName()  != null) customer.setLastName(request.lastName());
    if (request.phone()     != null) customer.setPhone(request.phone());

    return toResponse(customerRepository.save(customer));
  }

  @Override
  @Transactional
  public void changePassword(Long customerId, ChangePasswordRequest request) {
    Customer customer = findById(customerId);

    if (!passwordEncoder.matches(request.currentPassword(), customer.getPasswordHash())) {
      throw new UnauthorizedException(UnauthorizedIncorrectPassword.UNAUTHORIZED_INCORRECT_PASSWORD);
    }

    customer.setPasswordHash(passwordEncoder.encode(request.newPassword()));
    customerRepository.save(customer);

    // Revoke all refresh tokens — forces re-login on all devices after password change
    refreshTokenRepository.revokeAllByCustomerId(customerId);
  }

  // ── private helpers ───────────────────────────────────────────────

  private Customer findById(Long id) {
    return customerRepository.findById(id)
        .orElseThrow(() -> new ResourceNotFoundException(CustomerNotFound.CUSTOMER_NOT_FOUND, id));
  }

  private CustomerResponse toResponse(Customer c) {
    return new CustomerResponse(
        c.getId(),
        c.getEmail(),
        c.getFirstName(),
        c.getLastName(),
        c.getPhone(),
        c.getActive(),
        c.getCreatedAt()
    );
  }

}
