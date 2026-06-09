package com.barfstore.gateway.config;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.cloud.gateway.route.RouteLocator;
import org.springframework.test.context.ActiveProfiles;
import reactor.test.StepVerifier;

@SpringBootTest
@ActiveProfiles("test")
class GatewayConfigTest {

  @Autowired
  RouteLocator routeLocator;

  @Test
  @DisplayName("routeLocator → admin routes are registered")
  void routeLocator_adminRoutesRegistered() {
    StepVerifier.create(routeLocator.getRoutes()
            .filter(route -> route.getId().startsWith("admin")))
        .expectNextCount(2)
        .verifyComplete();
  }

}
