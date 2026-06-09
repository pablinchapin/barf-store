package com.barfstore.order.client;

import com.barfstore.order.dto.response.ProductStockResponse;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

@FeignClient(name = "product-service", url = "${feign.client.url.product-service:http://localhost:8081}")
public interface ProductClient {

  @GetMapping("/api/v1/products/{id}/stock")
  ProductStockResponse getProduct(@PathVariable Long id);

}
