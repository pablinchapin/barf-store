package com.barfstore.customer.dto.response;

public record AuthResponse (

    String accessToken,
    String refreshToken,
    long expiresIn,
    CustomerResponse customer
) {}
