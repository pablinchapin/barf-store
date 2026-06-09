package com.barfstore.order.service.impl;

import com.barfstore.common.exception.ResourceNotFoundException;
import com.barfstore.order.client.ProductClient;
import com.barfstore.order.config.CacheConfig;
import com.barfstore.order.dto.request.AddCartItemRequest;
import com.barfstore.order.dto.request.UpdateCartItemRequest;
import com.barfstore.order.dto.response.CartResponse;
import com.barfstore.order.dto.response.ProductStockResponse;
import com.barfstore.order.model.Cart;
import com.barfstore.order.model.CartItem;
import com.barfstore.order.repository.CartItemRepository;
import com.barfstore.order.repository.CartRepository;
import com.barfstore.order.service.CartService;

import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.CachePut;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CartServiceImpl implements CartService {

  private final CartRepository cartRepository;
  private final CartItemRepository cartItemRepository;
  private final ProductClient productClient;

  public CartServiceImpl(CartRepository cartRepository,
      CartItemRepository cartItemRepository,
      ProductClient productClient) {
    this.cartRepository = cartRepository;
    this.cartItemRepository = cartItemRepository;
    this.productClient = productClient;
  }

  @Override
  @Transactional(readOnly = true)
  @Cacheable(value = CacheConfig.CACHE_CART, key = "#customerId")
  public CartResponse getCart(Long customerId) {
    Cart cart = getOrCreateCart(customerId);
    return OrderMapper.toCartResponse(cart);
  }

  @Override
  @Transactional
  @CachePut(value = CacheConfig.CACHE_CART, key = "#customerId")
  public CartResponse addItem(Long customerId, AddCartItemRequest request) {
    ProductStockResponse product = productClient.getProduct(request.productId());

    if (!product.active()) {
      throw new ResourceNotFoundException("Product not found with id: {}", request.productId());
    }

    Cart cart = getOrCreateCart(customerId);

    cartItemRepository.findByCartIdAndProductId(cart.getId(), request.productId())
        .ifPresentOrElse(
            existing -> existing.setQuantity(existing.getQuantity() + request.quantity()),
            () -> {
              CartItem newItem = CartItem.builder()
                  .cart(cart)
                  .productId(request.productId())
                  .quantity(request.quantity())
                  .unitPrice(product.price())
                  .build();
              cart.getItems().add(newItem);
            }
        );

    cartRepository.save(cart);
    return OrderMapper.toCartResponse(cart);
  }

  @Override
  @Transactional
  @CachePut(value = CacheConfig.CACHE_CART, key = "#customerId")
  public CartResponse updateItem(Long customerId, Long productId, UpdateCartItemRequest request) {
    Cart cart = getCartOrThrow(customerId);

    CartItem item = cartItemRepository.findByCartIdAndProductId(cart.getId(), productId)
        .orElseThrow(() -> new ResourceNotFoundException(
            "Product {} not found in cart", productId));

    item.setQuantity(request.quantity());
    cartRepository.save(cart);
    return OrderMapper.toCartResponse(cart);
  }

  @Override
  @Transactional
  @CachePut(value = CacheConfig.CACHE_CART, key = "#customerId")
  public CartResponse removeItem(Long customerId, Long productId) {
    Cart cart = getCartOrThrow(customerId);
    cartItemRepository.deleteByCartIdAndProductId(cart.getId(), productId);
    cart.getItems().removeIf(i -> i.getProductId().equals(productId));
    return OrderMapper.toCartResponse(cart);
  }

  @Override
  @Transactional
  @CacheEvict(value = CacheConfig.CACHE_CART, key = "#customerId")
  public void clearCart(Long customerId) {
    cartRepository.findByCustomerId(customerId).ifPresent(cart -> {
      cart.getItems().clear();
      cartRepository.save(cart);
    });
  }

  // ── helpers ──────────────────────────────────────────────

  private Cart getOrCreateCart(Long customerId) {
    return cartRepository.findByCustomerIdWithItems(customerId)
        .orElseGet(() -> cartRepository.save(
            Cart.builder().customerId(customerId).build()));
  }

  private Cart getCartOrThrow(Long customerId) {
    return cartRepository.findByCustomerIdWithItems(customerId)
        .orElseThrow(() -> new ResourceNotFoundException(
            "Cart not found for customer {}", customerId));
  }

}
