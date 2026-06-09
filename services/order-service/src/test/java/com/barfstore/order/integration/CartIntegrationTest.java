package com.barfstore.order.integration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

import com.barfstore.order.BaseIntegrationTest;
import com.barfstore.order.TestJwtUtil;
import com.barfstore.order.client.ProductClient;
import com.barfstore.order.dto.request.AddCartItemRequest;
import com.barfstore.order.dto.response.CartResponse;
import com.barfstore.order.dto.response.ProductStockResponse;
import java.math.BigDecimal;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;

public class CartIntegrationTest extends BaseIntegrationTest {

  @Autowired
  TestRestTemplate restTemplate;
  @MockBean
  ProductClient productClient;

  @Test
  @DisplayName("POST /api/v1/cart/items → adds item and returns cart")
  void addItem_returnsCart() {
    when(productClient.getProduct(1L)).thenReturn(
        new ProductStockResponse(1L, "Chicken Raw", new BigDecimal("25.00"), 100, true));

    HttpHeaders headers = new HttpHeaders();
    headers.set("Authorization", "Bearer " + testToken(10L));
    headers.setContentType(MediaType.APPLICATION_JSON);

    HttpEntity<AddCartItemRequest> entity =
        new HttpEntity<>(new AddCartItemRequest(1L, 2), headers);

    ResponseEntity<CartResponse> response =
        restTemplate.postForEntity("/api/v1/cart/items", entity, CartResponse.class);

    assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
    assertThat(response.getBody()).isNotNull();
    assertThat(response.getBody().items()).hasSize(1);
  }

  // Generates a minimal signed JWT for test customer
  private String testToken(Long customerId) {
    // Delegate to a shared test JWT utility — same pattern as customer/product services
    return TestJwtUtil.generateToken(customerId.toString(), "CUSTOMER");
  }

}
