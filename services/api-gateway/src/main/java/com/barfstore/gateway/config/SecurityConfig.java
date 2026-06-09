package com.barfstore.gateway.config;

import com.barfstore.gateway.filter.JwtAuthenticationFilter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.reactive.EnableWebFluxSecurity;
import org.springframework.security.config.web.server.SecurityWebFiltersOrder;
import org.springframework.security.config.web.server.ServerHttpSecurity;
import org.springframework.security.web.server.SecurityWebFilterChain;

@Configuration
@EnableWebFluxSecurity
public class SecurityConfig {

  @Value("${jwt.secret}")
  private String jwtSecret;

  @Bean
  public SecurityWebFilterChain springSecurityFilterChain(ServerHttpSecurity http) {
    return http
        .csrf(ServerHttpSecurity.CsrfSpec::disable)
        .httpBasic(ServerHttpSecurity.HttpBasicSpec::disable)
        .formLogin(ServerHttpSecurity.FormLoginSpec::disable)
        .authorizeExchange(exchanges -> exchanges
            .pathMatchers(
                "/api/v1/auth/**",
                "/api/v1/products/**",
                "/api/v1/categories/**",
                "/api/v1/animal-types/**",
                "/actuator/health",
                "/v3/api-docs/**",
                "/swagger-ui/**"
            ).permitAll()
            .pathMatchers("/api/v1/admin/**").hasRole("ADMIN")
            .anyExchange().authenticated()
        )
        .addFilterBefore(new JwtAuthenticationFilter(jwtSecret),
            SecurityWebFiltersOrder.AUTHENTICATION)
        .build();
  }

}
