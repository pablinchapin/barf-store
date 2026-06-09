package com.barfstore.product.service.impl;

import com.barfstore.common.dto.PageResponse;
import com.barfstore.common.exception.ConflictException;
import com.barfstore.common.exception.ResourceNotFoundException;
import com.barfstore.product.dto.request.ProductRequest;
import com.barfstore.product.dto.response.ProductResponse;
import com.barfstore.product.dto.response.ProductStockResponse;
import com.barfstore.product.model.Category;
import com.barfstore.product.model.Inventory;
import com.barfstore.product.model.Product;
import com.barfstore.product.repository.CategoryRepository;
import com.barfstore.product.repository.InventoryRepository;
import com.barfstore.product.repository.ProductRepository;
import com.barfstore.product.service.ProductService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ProductServiceImpl implements ProductService {

  private final ProductRepository productRepository;
  private final CategoryRepository categoryRepository;
  private final InventoryRepository inventoryRepository;

  public ProductServiceImpl(
      ProductRepository productRepository,
      CategoryRepository categoryRepository,
      InventoryRepository inventoryRepository) {
    this.productRepository = productRepository;
    this.categoryRepository = categoryRepository;
    this.inventoryRepository = inventoryRepository;
  }

  @Override
  @Transactional(readOnly = true)
  public PageResponse<ProductResponse> findAll(
      Long categoryId, String animalTypeSlug, Pageable pageable) {
    Page<Product> page;

    if (animalTypeSlug != null) {
      page = productRepository.findByAnimalTypeSlug(animalTypeSlug, true, pageable);
    } else if (categoryId != null) {
      page = productRepository.findByCategoryIdAndActiveTrue(categoryId, pageable);
    } else {
      page = productRepository.findByActiveTrue(pageable);
    }

    return PageResponse.from(page, ProductMapper::toResponse);
  }

  @Override
  @Transactional(readOnly = true)
  public ProductResponse findById(Long id) {
    return ProductMapper.toResponse(findProduct(id));
  }

  @Override
  @Transactional(readOnly = true)
  public ProductResponse findBySlug(String slug) {
    return productRepository
        .findBySlug(slug)
        .map(ProductMapper::toResponse)
        .orElseThrow(() -> new ResourceNotFoundException("Product not found: {}", slug));
  }

  @Override
  @Transactional
  public ProductResponse create(ProductRequest request) {
    Category category = findCategory(request.categoryId());

    String slug = slugify(request.name());
    if (productRepository.existsBySlug(slug)) {
      throw new ConflictException("Product slug already exists: {}" + slug);
    }

    Product product =
        Product.builder()
            .name(request.name())
            .slug(slug)
            .description(request.description())
            .category(category)
            .price(request.price())
            .weightGrams(request.weightGrams())
            .imageUrl(request.imageUrl())
            .build();

    product = productRepository.save(product);

    // Bootstrap inventory at zero when product is created
    inventoryRepository.save(Inventory.builder().product(product).build());

    return ProductMapper.toResponse(product);
  }

  @Override
  @Transactional
  public ProductResponse update(Long id, ProductRequest request) {
    Product product = findProduct(id);
    Category category = findCategory(request.categoryId());

    product.setName(request.name());
    product.setSlug(slugify(request.name()));
    product.setDescription(request.description());
    product.setCategory(category);
    product.setPrice(request.price());
    product.setWeightGrams(request.weightGrams());
    product.setImageUrl(request.imageUrl());

    return ProductMapper.toResponse(productRepository.save(product));
  }

  @Override
  @Transactional
  public void deactivate(Long id) {
    Product product = findProduct(id);
    product.setActive(false);
    productRepository.save(product);
  }

  @Override
  public ProductStockResponse getProductStock(Long id) {
    Product product = productRepository.findById(id)
        .orElseThrow(() -> new ResourceNotFoundException("Product not found: {}", id));

    int available = product.getInventory() != null
        ? product.getInventory().available()
        : 0;

    return new ProductStockResponse(
        product.getId(),
        product.getName(),
        product.getPrice(),
        available,
        product.getActive()
    );
  }

  // ── private helpers ───────────────────────────────────────────────
  private Product findProduct(Long id) {
    return productRepository
        .findById(id)
        .orElseThrow(() -> new ResourceNotFoundException("Product not found: {}", id));
  }

  private Category findCategory(Long id) {
    return categoryRepository
        .findById(id)
        .orElseThrow(() -> new ResourceNotFoundException("Category not found: {}", id));
  }

  private String slugify(String name) {
    return name.toLowerCase().replaceAll("[^a-z0-9]+", "-").replaceAll("^-|-$", "");
  }
}
