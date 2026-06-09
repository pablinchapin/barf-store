package com.barfstore.product.service;

import com.barfstore.common.dto.PageResponse;
import com.barfstore.product.dto.request.ProductRequest;
import com.barfstore.product.dto.response.ProductResponse;
import com.barfstore.product.dto.response.ProductStockResponse;
import org.springframework.data.domain.Pageable;

public interface ProductService {

  PageResponse<ProductResponse> findAll(Long categoryId, String animalTypeSlug, Pageable pageable);

  ProductResponse findById(Long id);

  ProductResponse findBySlug(String slug);

  ProductResponse create(ProductRequest request);

  ProductResponse update(Long id, ProductRequest request);

  void deactivate(Long id);

  ProductStockResponse getProductStock(Long id);
}
