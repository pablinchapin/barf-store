package com.barfstore.gateway.config;

import org.springframework.cloud.gateway.filter.ratelimit.KeyResolver;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;
import reactor.core.publisher.Mono;

@Configuration
public class RateLimiterConfig {

  // Resolves rate limit key by authenticated user subject (JWT sub claim)
  // Falls back to IP when unauthenticated
  @Bean
  @Primary
  public KeyResolver userKeyResolver() {
    return exchange -> exchange.getPrincipal()
        .map(principal -> "user:" + principal.getName())
        .switchIfEmpty(Mono.just("ip:" + getIp(exchange)));
  }

  // Resolves rate limit key by IP — used for public routes
  @Bean
  public KeyResolver ipKeyResolver() {
    return exchange -> Mono.just("ip:" + getIp(exchange));
  }

  private String getIp(org.springframework.web.server.ServerWebExchange exchange) {
    var address = exchange.getRequest().getRemoteAddress();
    return address != null ? address.getAddress().getHostAddress() : "unknown";
  }

}
