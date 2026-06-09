package com.barfstore.customer.service;

import com.barfstore.customer.model.Customer;

public interface JwtService {

  String generateAccessToken(Customer customer);

  String generateRefreshToken(Customer customer);

  Long extractCustomerId(String token);

  boolean isAccessTokenValid(String token);

  long getAccessTokenExpirationMs();

}
