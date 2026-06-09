package com.barfstore.gateway.filter;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import java.nio.charset.StandardCharsets;
import java.util.List;
import javax.crypto.SecretKey;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.http.server.reactive.ServerHttpRequestDecorator;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.ReactiveSecurityContextHolder;
import org.springframework.web.server.ServerWebExchange;
import org.springframework.web.server.WebFilter;
import org.springframework.web.server.WebFilterChain;
import reactor.core.publisher.Mono;

public class JwtAuthenticationFilter implements WebFilter {

  private static final Logger log = LoggerFactory.getLogger(JwtAuthenticationFilter.class);
  private static final String BEARER_PREFIX = "Bearer ";

  private final String jwtSecret;

  public JwtAuthenticationFilter(String jwtSecret) {
    this.jwtSecret = jwtSecret;
  }

  @Override
  public Mono<Void> filter(ServerWebExchange exchange, WebFilterChain chain) {

    String path = exchange.getRequest().getPath().value();

    // Skip JWT validation for public paths
    if (isPublicPath(path)) {
      return chain.filter(exchange);
    }

    String authHeader = exchange.getRequest()
        .getHeaders()
        .getFirst(HttpHeaders.AUTHORIZATION);

    if (authHeader == null || !authHeader.startsWith(BEARER_PREFIX)) {
      return chain.filter(exchange);
    }

    String token = authHeader.substring(BEARER_PREFIX.length());

    try {
      SecretKey key = Keys.hmacShaKeyFor(
          jwtSecret.getBytes(StandardCharsets.UTF_8));

      Claims claims = Jwts.parser()
          .verifyWith(key)
          .build()
          .parseSignedClaims(token)
          .getPayload();

      String subject = claims.getSubject();
      String role    = claims.get("role", String.class);

      List<SimpleGrantedAuthority> authorities = role != null
          ? List.of(new SimpleGrantedAuthority("ROLE_" + role))
          : List.of();

      UsernamePasswordAuthenticationToken auth =
          new UsernamePasswordAuthenticationToken(subject, null, authorities);

      log.debug("About to mutate exchange headers for subject: {}", subject);

      HttpHeaders mutableHeaders = new HttpHeaders();
      mutableHeaders.putAll(exchange.getRequest().getHeaders());
      mutableHeaders.set("X-User-Id", subject);
      mutableHeaders.set("X-User-Role", role != null ? role : "");

      ServerHttpRequest mutatedRequest = new ServerHttpRequestDecorator(exchange.getRequest()) {
        @Override
        public HttpHeaders getHeaders() {
          return HttpHeaders.readOnlyHttpHeaders(mutableHeaders);
        }
      };

      ServerWebExchange mutatedExchange = exchange.mutate()
          .request(mutatedRequest)
          .build();


      log.debug("JWT validated — subject: {} role: {}", subject, role);

      return chain.filter(mutatedExchange)
          .contextWrite(ReactiveSecurityContextHolder
              .withAuthentication(auth));

    } catch (JwtException ex) {
      log.warn("Invalid JWT token — reason: {}", ex.getMessage());
      exchange.getResponse().setStatusCode(HttpStatus.UNAUTHORIZED);
      return exchange.getResponse().setComplete();
    }
  }

  private boolean isPublicPath(String path) {
    return path.startsWith("/api/v1/auth/") ||
        path.startsWith("/api/v1/products") ||
        path.startsWith("/api/v1/categories") ||
        path.startsWith("/api/v1/animal-types") ||
        path.startsWith("/v3/api-docs") ||
        path.startsWith("/swagger-ui") ||
        path.equals("/actuator/health");
  }

}
