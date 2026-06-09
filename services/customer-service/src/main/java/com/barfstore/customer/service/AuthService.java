package com.barfstore.customer.service;

import com.barfstore.customer.dto.request.LoginRequest;
import com.barfstore.customer.dto.request.RefreshTokenRequest;
import com.barfstore.customer.dto.request.RegisterRequest;
import com.barfstore.customer.dto.response.AuthResponse;

public interface AuthService {

  AuthResponse register(RegisterRequest request);

  AuthResponse login(LoginRequest request);

  AuthResponse refresh(RefreshTokenRequest request);

  void logout(Long customerId, RefreshTokenRequest request);

}
