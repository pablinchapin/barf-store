package com.barfstore.gateway.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.gateway.route.RouteLocator;
import org.springframework.cloud.gateway.route.builder.RouteLocatorBuilder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class GatewayConfig {

  @Value("${PRODUCT_SERVICE_URL:http://localhost:8081}")
  private String productServiceUrl;

  @Value("${ORDER_SERVICE_URL:http://localhost:8082}")
  private String orderServiceUrl;

  // Routes are primarily defined in application.yml for clarity.
  // This bean is the extension point for programmatic routes
  // that need dynamic logic (e.g. A/B testing, canary releases).
  @Bean
  public RouteLocator customRouteLocator(RouteLocatorBuilder builder) {
    return builder.routes()
        // Admin-only route — enforced at gateway level
        // frontend-admin talks to all services under /api/v1/admin/**
        .route("admin-product-service", r -> r
            .path("/api/v1/admin/products/**")
            .and().header("X-User-Role", "ADMIN")
            .filters(f -> f
                .rewritePath(
                    "/api/v1/admin/products/(?<segment>.*)",
                    "/api/v1/products/${segment}"
                )
                .addRequestHeader("X-Internal-Request", "true")
            )
            //.uri("${PRODUCT_SERVICE_URL:http://localhost:8081}")
            .uri(productServiceUrl)
        )
        .route("admin-order-service", r -> r
            .path("/api/v1/admin/orders/**")
            .and().header("X-User-Role", "ADMIN")
            .filters(f -> f
                .rewritePath(
                    "/api/v1/admin/orders/(?<segment>.*)",
                    "/api/v1/orders/${segment}"
                )
                .addRequestHeader("X-Internal-Request", "true")
            )
            //.uri("${ORDER_SERVICE_URL:http://localhost:8082}")
            .uri(orderServiceUrl)
        )
        .build();
  }

}
