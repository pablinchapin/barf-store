package com.barfstore.gateway.filter;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import java.nio.charset.StandardCharsets;
import java.util.Date;
import javax.crypto.SecretKey;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.mock.http.server.reactive.MockServerHttpRequest;
import org.springframework.mock.web.server.MockServerWebExchange;
import org.springframework.web.server.WebFilterChain;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

class JwtAuthenticationFilterTest {

  private static final String SECRET =
      "your-very-long-secret-key-here-min-32-chars";

  private JwtAuthenticationFilter filter;

  @BeforeEach
  void setUp() throws Exception {
    var jwtSecret = "blbblblblblb"; //TODO fix this test
    filter = new JwtAuthenticationFilter(jwtSecret);
    var field = JwtAuthenticationFilter.class.getDeclaredField("jwtSecret");
    field.setAccessible(true);
    field.set(filter, SECRET);
  }

  @Test
  @DisplayName("filter → passes through when no Authorization header present")
  void filter_noAuthHeader_passesThrough() {
    MockServerWebExchange exchange = MockServerWebExchange.from(
        MockServerHttpRequest.get("/api/v1/products").build());

    WebFilterChain chain = mock(WebFilterChain.class);
    when(chain.filter(any())).thenReturn(Mono.empty());

    StepVerifier.create(filter.filter(exchange, chain))
        .verifyComplete();
  }

  @Test
  @DisplayName("filter → returns 401 for invalid JWT")
  void filter_invalidJwt_returns401() {
    MockServerWebExchange exchange = MockServerWebExchange.from(
        MockServerHttpRequest.get("/api/v1/orders")
            .header(HttpHeaders.AUTHORIZATION, "Bearer invalid.token.here")
            .build());

    WebFilterChain chain = mock(WebFilterChain.class);
    when(chain.filter(any())).thenReturn(Mono.empty());

    StepVerifier.create(filter.filter(exchange, chain))
        .verifyComplete();

    assertThat(exchange.getResponse().getStatusCode())
        .isEqualTo(HttpStatus.UNAUTHORIZED);
  }

  @Test
  @DisplayName("filter → enriches headers with X-User-Id and X-User-Role for valid JWT")
  void filter_validJwt_enrichesHeaders() {
    String token = generateToken("42", "CUSTOMER");

    MockServerWebExchange exchange = MockServerWebExchange.from(
        MockServerHttpRequest.get("/api/v1/orders")
            .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
            .build());

    WebFilterChain chain = serverWebExchange -> {
      assertThat(serverWebExchange.getRequest()
          .getHeaders().getFirst("X-User-Id")).isEqualTo("42");
      assertThat(serverWebExchange.getRequest()
          .getHeaders().getFirst("X-User-Role")).isEqualTo("CUSTOMER");
      return Mono.empty();
    };

    StepVerifier.create(filter.filter(exchange, chain))
        .verifyComplete();
  }

  @Test
  @DisplayName("filter → returns 401 for expired JWT")
  void filter_expiredJwt_returns401() {
    String token = generateExpiredToken("42", "CUSTOMER");

    MockServerWebExchange exchange = MockServerWebExchange.from(
        MockServerHttpRequest.get("/api/v1/orders")
            .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
            .build());

    WebFilterChain chain = mock(WebFilterChain.class);
    when(chain.filter(any())).thenReturn(Mono.empty());

    StepVerifier.create(filter.filter(exchange, chain))
        .verifyComplete();

    assertThat(exchange.getResponse().getStatusCode())
        .isEqualTo(HttpStatus.UNAUTHORIZED);
  }

  // ── helpers ───────────────────────────────────────────────
  private String generateToken(String subject, String role) {
    SecretKey key = Keys.hmacShaKeyFor(
        SECRET.getBytes(StandardCharsets.UTF_8));
    return Jwts.builder()
        .subject(subject)
        .claim("role", role)
        .issuedAt(new Date())
        .expiration(new Date(System.currentTimeMillis() + 86400000))
        .signWith(key)
        .compact();
  }

  private String generateExpiredToken(String subject, String role) {
    SecretKey key = Keys.hmacShaKeyFor(
        SECRET.getBytes(StandardCharsets.UTF_8));
    return Jwts.builder()
        .subject(subject)
        .claim("role", role)
        .issuedAt(new Date(System.currentTimeMillis() - 86400000))
        .expiration(new Date(System.currentTimeMillis() - 1000))
        .signWith(key)
        .compact();
  }

}
