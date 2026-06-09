package com.barfstore.common.security;

import java.util.List;
import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "jwt")
public record JwtProperties(
    String secret,
    long expirationMs,
    List<String> permitPaths,
    List<String> publicGetPaths
) {

  public JwtProperties {
    permitPaths = permitPaths == null ? List.of() : List.copyOf(permitPaths);
    publicGetPaths = publicGetPaths == null ? List.of() : List.copyOf(publicGetPaths);
  }
}
