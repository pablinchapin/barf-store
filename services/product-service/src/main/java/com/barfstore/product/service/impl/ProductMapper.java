package com.barfstore.product.service.impl;

import com.barfstore.product.dto.response.AnimalTypeResponse;
import com.barfstore.product.dto.response.CategoryResponse;
import com.barfstore.product.dto.response.InventoryResponse;
import com.barfstore.product.dto.response.ProductResponse;
import com.barfstore.product.model.AnimalType;
import com.barfstore.product.model.Category;
import com.barfstore.product.model.Inventory;
import com.barfstore.product.model.Product;

final class ProductMapper {

  private ProductMapper() {}

  static AnimalTypeResponse toResponse(AnimalType a) {
    return new AnimalTypeResponse(
        a.getId(), a.getName(), a.getSlug(), a.getActive(), a.getCreatedAt());
  }

  static CategoryResponse toResponse(Category c) {
    return new CategoryResponse(
        c.getId(),
        c.getName(),
        c.getSlug(),
        toResponse(c.getAnimalType()),
        c.getDescription(),
        c.getActive(),
        c.getCreatedAt());
  }

  static ProductResponse toResponse(Product p) {
    return new ProductResponse(
        p.getId(),
        p.getName(),
        p.getSlug(),
        p.getDescription(),
        toResponse(p.getCategory()),
        p.getPrice(),
        p.getWeightGrams(),
        p.getImageUrl(),
        p.getActive(),
        p.getCreatedAt(),
        p.getUpdatedAt());
  }

  static InventoryResponse toResponse(Inventory i) {
    return new InventoryResponse(
        i.getProduct().getId(),
        i.getQuantity(),
        i.getReserved(),
        i.available(),
        i.getLowStockThreshold(),
        i.getUpdatedAt());
  }
}
