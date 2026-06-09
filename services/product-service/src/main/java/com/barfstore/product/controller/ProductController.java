package com.barfstore.product.controller;

import com.barfstore.common.dto.PageResponse;
import com.barfstore.product.dto.request.ProductRequest;
import com.barfstore.product.dto.response.ProductResponse;
import com.barfstore.product.dto.response.ProductStockResponse;
import com.barfstore.product.service.ProductService;
import jakarta.validation.Valid;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/products")
public class ProductController {

  private final ProductService productService;

  public ProductController(ProductService productService) {
    this.productService = productService;
  }

  @GetMapping
  public ResponseEntity<PageResponse<ProductResponse>> findAll(
      @RequestParam(required = false) Long categoryId,
      @RequestParam(required = false) String animalTypeSlug,
      @RequestParam(defaultValue = "0") int page,
      @RequestParam(defaultValue = "20") int size) {

    var pageable = PageRequest.of(page, size, Sort.by("name").ascending());
    return ResponseEntity.ok(productService.findAll(categoryId, animalTypeSlug, pageable));
  }

  @GetMapping("/{id}")
  public ResponseEntity<ProductResponse> findById(@PathVariable Long id) {
    return ResponseEntity.ok(productService.findById(id));
  }

  @GetMapping("/{id}/stock")
  public ResponseEntity<ProductStockResponse> getStock(
      @PathVariable Long id
  ){
    return ResponseEntity.ok(productService.getProductStock(id));
  }

  @GetMapping("/slug/{slug}")
  public ResponseEntity<ProductResponse> findBySlug(@PathVariable String slug) {
    return ResponseEntity.ok(productService.findBySlug(slug));
  }

  @PostMapping
  @PreAuthorize("hasRole('ADMIN')")
  public ResponseEntity<ProductResponse> create(@Valid @RequestBody ProductRequest request) {
    return ResponseEntity.status(HttpStatus.CREATED).body(productService.create(request));
  }

  @PutMapping("/{id}")
  @PreAuthorize("hasRole('ADMIN')")
  public ResponseEntity<ProductResponse> update(
      @PathVariable Long id, @Valid @RequestBody ProductRequest request) {
    return ResponseEntity.ok(productService.update(id, request));
  }

  @DeleteMapping("/{id}")
  @PreAuthorize("hasRole('ADMIN')")
  public ResponseEntity<Void> deactivate(@PathVariable Long id) {
    productService.deactivate(id);
    return ResponseEntity.noContent().build();
  }
}
