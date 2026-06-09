package com.barfstore.gateway.filter;

import java.time.Instant;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

@Component
public class RequestLoggingFilter implements GlobalFilter, Ordered {

  private static final Logger log = LoggerFactory.getLogger(RequestLoggingFilter.class);
  private static final String START_TIME_ATTR = "startTime";

  @Override
  public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
    exchange.getAttributes().put(START_TIME_ATTR, Instant.now().toEpochMilli());

    ServerHttpRequest request = exchange.getRequest();
    String userId = request.getHeaders().getFirst("X-User-Id");

    log.info("→ {} {} | user: {} | id: {}",
        request.getMethod(),
        request.getURI().getPath(),
        userId != null ? userId : "anonymous",
        request.getId()
    );

    return chain.filter(exchange).doFinally(signalType -> {
      Long startTime = exchange.getAttribute(START_TIME_ATTR);
      long duration = startTime != null
          ? Instant.now().toEpochMilli() - startTime : -1;

      log.info("← {} {} | status: {} | {}ms",
          request.getMethod(),
          request.getURI().getPath(),
          exchange.getResponse().getStatusCode(),
          duration
      );
    });
  }

  @Override
  public int getOrder() {
    return Ordered.LOWEST_PRECEDENCE;
  }

}
