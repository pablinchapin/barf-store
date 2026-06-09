package com.barfstore.customer.service.impl;

import com.barfstore.common.exception.ConflictException;
import com.barfstore.common.exception.UnauthorizedException;
import com.barfstore.common.formatter.ResourceMessages.UnauthorizedAccountInactive;
import com.barfstore.common.formatter.ResourceMessages.UnauthorizedInvalidCredentials;
import com.barfstore.common.formatter.ResourceMessages.UnauthorizedInvalidOrExpiredToken;
import com.barfstore.customer.dto.request.LoginRequest;
import com.barfstore.customer.dto.request.RefreshTokenRequest;
import com.barfstore.customer.dto.request.RegisterRequest;
import com.barfstore.customer.dto.response.AuthResponse;
import com.barfstore.customer.dto.response.CustomerResponse;
import com.barfstore.customer.model.Customer;
import com.barfstore.customer.model.RefreshToken;
import com.barfstore.customer.repository.CustomerRepository;
import com.barfstore.customer.repository.RefreshTokenRepository;
import com.barfstore.customer.service.AuthService;
import com.barfstore.customer.service.JwtService;
import java.time.Instant;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class AuthServiceImpl implements AuthService {

  private final CustomerRepository customerRepository;
  private final RefreshTokenRepository refreshTokenRepository;
  private final PasswordEncoder passwordEncoder;
  private final JwtService jwtService;

  @Value("${app.jwt.refresh-token-expiration-ms}")
  private long refreshTokenExpirationMs;

  @Override
  @Transactional
  public AuthResponse register(RegisterRequest request) {
    if (customerRepository.existsByEmail(request.email())) {
      throw new ConflictException("Email already registered: {}", request.email());
    }

    Customer customer = Customer.builder()
        .email(request.email())
        .passwordHash(passwordEncoder.encode(request.password()))
        .firstName(request.firstName())
        .lastName(request.lastName())
        .phone(request.phone())
        .build();

    return buildAuthResponse(customerRepository.save(customer));
  }

  @Override
  @Transactional
  public AuthResponse login(LoginRequest request) {
    Customer customer = customerRepository.findByEmail(request.email())
        .orElseThrow(() -> new UnauthorizedException(UnauthorizedInvalidCredentials.UNAUTHORIZED_INVALID_CREDENTIALS, request.email()));

    if (!passwordEncoder.matches(request.password(), customer.getPasswordHash())) {
      throw new UnauthorizedException(UnauthorizedInvalidCredentials.UNAUTHORIZED_INVALID_CREDENTIALS, request.email());
    }

    if (!customer.getActive()) {
      throw new UnauthorizedException(UnauthorizedAccountInactive.UNAUTHORIZED_ACCOUNT_INACTIVE, request.email());
    }

    return buildAuthResponse(customer);
  }

  @Override
  @Transactional
  public AuthResponse refresh(RefreshTokenRequest request) {
    RefreshToken stored = refreshTokenRepository.findByToken(request.refreshToken())
        .orElseThrow(() -> new UnauthorizedException(UnauthorizedInvalidOrExpiredToken.UNAUTHORIZED_INVALID_OR_EXPIRED_TOKEN));

    if (!stored.isValid()) {
      throw new UnauthorizedException(UnauthorizedInvalidOrExpiredToken.UNAUTHORIZED_INVALID_OR_EXPIRED_TOKEN);
    }

    // Rotate: revoke old, issue new
    stored.setRevoked(true);
    refreshTokenRepository.save(stored);

    return buildAuthResponse(stored.getCustomer());
  }

  @Override
  @Transactional
  public void logout(Long customerId, RefreshTokenRequest request) {
    refreshTokenRepository.findByToken(request.refreshToken())
        .ifPresent(token -> {
          token.setRevoked(true);
          refreshTokenRepository.save(token);
        });
  }

  // ── private helpers ───────────────────────────────────────────────
  private AuthResponse buildAuthResponse(Customer customer) {
    String accessToken       = jwtService.generateAccessToken(customer);
    String refreshTokenValue = jwtService.generateRefreshToken(customer);

    refreshTokenRepository.save(RefreshToken.builder()
        .customer(customer)
        .token(refreshTokenValue)
        .expiresAt(Instant.now().plusMillis(refreshTokenExpirationMs))
        .build());

    return new AuthResponse(
        accessToken,
        refreshTokenValue,
        jwtService.getAccessTokenExpirationMs() / 1000,
        toCustomerResponse(customer)
    );
  }

  private CustomerResponse toCustomerResponse(Customer c) {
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
