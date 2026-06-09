package com.barfstore.product.controller;

import com.barfstore.product.dto.request.InventoryUpdateRequest;
import com.barfstore.product.dto.response.InventoryResponse;
import com.barfstore.product.service.InventoryService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/inventory")
public class InventoryController {

  private final InventoryService inventoryService;

  public InventoryController(InventoryService inventoryService) {
    this.inventoryService = inventoryService;
  }

  @GetMapping("/{productId}")
  public ResponseEntity<InventoryResponse> findByProductId(@PathVariable Long productId) {
    return ResponseEntity.ok(inventoryService.findByProductId(productId));
  }

  @PatchMapping("/{productId}")
  @PreAuthorize("hasRole('ADMIN')")
  public ResponseEntity<InventoryResponse> applyDelta(
      @PathVariable Long productId,
      @Valid @RequestBody InventoryUpdateRequest request) {
    return ResponseEntity.ok(inventoryService.applyDelta(productId, request));
  }
}
