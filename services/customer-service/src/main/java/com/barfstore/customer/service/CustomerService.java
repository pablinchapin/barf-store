package com.barfstore.customer.service;

import com.barfstore.customer.dto.request.ChangePasswordRequest;
import com.barfstore.customer.dto.request.UpdateProfileRequest;
import com.barfstore.customer.dto.response.CustomerResponse;

public interface CustomerService {

  CustomerResponse getProfile(Long customerId);

  CustomerResponse updateProfile(Long customerId, UpdateProfileRequest request);

  void changePassword(Long customerId, ChangePasswordRequest request);

}
