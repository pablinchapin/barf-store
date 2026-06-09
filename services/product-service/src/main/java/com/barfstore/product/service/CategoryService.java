package com.barfstore.product.service;

import com.barfstore.product.dto.request.CategoryRequest;
import com.barfstore.product.dto.response.CategoryResponse;
import java.util.List;

public interface CategoryService {

  List<CategoryResponse> findAll(String animalTypeSlug);

  CategoryResponse findById(Long id);

  CategoryResponse create(CategoryRequest request);

  CategoryResponse update(Long id, CategoryRequest request);
}
