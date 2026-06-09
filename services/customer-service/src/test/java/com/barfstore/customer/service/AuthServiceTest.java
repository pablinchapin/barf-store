package com.barfstore.customer.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.barfstore.common.exception.ConflictException;
import com.barfstore.common.exception.UnauthorizedException;
import com.barfstore.customer.dto.request.LoginRequest;
import com.barfstore.customer.dto.request.RegisterRequest;
import com.barfstore.customer.dto.response.AuthResponse;
import com.barfstore.customer.model.Customer;
import com.barfstore.customer.repository.CustomerRepository;
import com.barfstore.customer.repository.RefreshTokenRepository;
import com.barfstore.customer.service.impl.AuthServiceImpl;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;


@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

  @Mock
  private CustomerRepository customerRepository;
  @Mock private RefreshTokenRepository refreshTokenRepository;
  @Mock private PasswordEncoder passwordEncoder;
  @Mock private JwtService jwtService;

  @InjectMocks
  private AuthServiceImpl authService;

  @BeforeEach
  void setUp() {
    ReflectionTestUtils.setField(authService, "refreshTokenExpirationMs", 604800000L);
  }

  @Test
  void register_success() {
    // Records are constructed directly — no setters needed
    var request = new RegisterRequest("john@example.com", "password123", "John", "Doe", null);

    when(customerRepository.existsByEmail("john@example.com")).thenReturn(false);
    when(passwordEncoder.encode("password123")).thenReturn("hashed");
    when(customerRepository.save(any())).thenAnswer(inv -> {
      Customer c = inv.getArgument(0);
      ReflectionTestUtils.setField(c, "id", 1L);
      return c;
    });
    when(jwtService.generateAccessToken(any())).thenReturn("access-token");
    when(jwtService.generateRefreshToken(any())).thenReturn("refresh-token");
    when(jwtService.getAccessTokenExpirationMs()).thenReturn(900000L);
    when(refreshTokenRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

    AuthResponse response = authService.register(request);

    // Records use accessors (no "get" prefix) — e.g. response.accessToken() not response.getAccessToken()
    assertThat(response.accessToken()).isEqualTo("access-token");
    assertThat(response.customer().email()).isEqualTo("john@example.com");
    assertThat(response.expiresIn()).isEqualTo(900L);
  }

  @Test
  void register_throwsConflict_whenEmailExists() {
    var request = new RegisterRequest("existing@example.com", "password123", "Jane", "Doe", null);

    when(customerRepository.existsByEmail("existing@example.com")).thenReturn(true);

    assertThatThrownBy(() -> authService.register(request))
        .isInstanceOf(ConflictException.class)
        .hasMessageContaining("already registered");

    verify(customerRepository, never()).save(any());
  }

  @Test
  void login_throwsUnauthorized_whenPasswordWrong() {
    var customer = Customer.builder()
        .email("john@example.com")
        .passwordHash("hashed")
        .firstName("John")
        .lastName("Doe")
        .active(true)
        .build();

    var request = new LoginRequest("john@example.com", "wrongpassword");

    when(customerRepository.findByEmail("john@example.com")).thenReturn(Optional.of(customer));
    when(passwordEncoder.matches("wrongpassword", "hashed")).thenReturn(false);

    assertThatThrownBy(() -> authService.login(request))
        .isInstanceOf(UnauthorizedException.class)
        .hasMessageContaining("Invalid credentials");
  }

  @Test
  void login_throwsUnauthorized_whenCustomerNotFound() {
    var request = new LoginRequest("nobody@example.com", "password123");

    when(customerRepository.findByEmail("nobody@example.com")).thenReturn(Optional.empty());

    assertThatThrownBy(() -> authService.login(request))
        .isInstanceOf(UnauthorizedException.class)
        .hasMessageContaining("Invalid credentials");
  }

}