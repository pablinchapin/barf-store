package com.barfstore.customer.service.impl;


import com.barfstore.customer.model.Customer;
import com.barfstore.customer.service.JwtService;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import java.nio.charset.StandardCharsets;
import java.util.Date;
import javax.crypto.SecretKey;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class JwtServiceImpl implements JwtService {

  @Value("${app.jwt.secret}")
  private String secret;

  @Value("${app.jwt.access-token-expiration-ms}")
  private long accessTokenExpirationMs;

  @Value("${app.jwt.refresh-token-expiration-ms}")
  private long refreshTokenExpirationMs;

  @Override
  public String generateAccessToken(Customer customer) {
    return buildToken(customer, accessTokenExpirationMs, "access");
  }

  @Override
  public String generateRefreshToken(Customer customer) {
    return buildToken(customer, refreshTokenExpirationMs, "refresh");
  }

  @Override
  public Long extractCustomerId(String token) {
    return Long.parseLong(extractClaims(token).getSubject());
  }

  @Override
  public boolean isAccessTokenValid(String token) {
    try {
      Claims claims = extractClaims(token);
      return !claims.getExpiration().before(new Date())
          && "access".equals(claims.get("type", String.class));
    } catch (Exception e) {
      return false;
    }
  }

  @Override
  public long getAccessTokenExpirationMs() {
    return accessTokenExpirationMs;
  }

  // ── private helpers ───────────────────────────────────────────────
  private String buildToken(Customer customer, long expirationMs, String type) {
    Date now = new Date();
    return Jwts.builder()
        .subject(customer.getId().toString())
        .claim("email", customer.getEmail())
        .claim("role", customer.getRole().name())
        .claim("type", type)
        .issuedAt(now)
        .expiration(new Date(now.getTime() + expirationMs))
        .signWith(signingKey())
        .compact();
  }

  private Claims extractClaims(String token) {
    return Jwts.parser()
        .verifyWith(signingKey())
        .build()
        .parseSignedClaims(token)
        .getPayload();
  }

  private SecretKey signingKey() {
    return Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
  }

}
