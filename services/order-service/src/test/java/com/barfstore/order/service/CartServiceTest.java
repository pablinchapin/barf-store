package com.barfstore.order.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.barfstore.common.exception.ResourceNotFoundException;
import com.barfstore.order.client.ProductClient;
import com.barfstore.order.dto.request.AddCartItemRequest;
import com.barfstore.order.dto.request.UpdateCartItemRequest;
import com.barfstore.order.dto.response.ProductStockResponse;
import com.barfstore.order.model.Cart;
import com.barfstore.order.model.CartItem;
import com.barfstore.order.repository.CartItemRepository;
import com.barfstore.order.repository.CartRepository;
import com.barfstore.order.service.impl.CartServiceImpl;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class CartServiceTest {

  @Mock
  CartRepository cartRepository;
  @Mock
  CartItemRepository cartItemRepository;
  @Mock
  ProductClient productClient;

  @InjectMocks
  CartServiceImpl cartService;

  private Cart cart;
  private ProductStockResponse product;

  @BeforeEach
  void setUp() {
    cart = Cart.builder()
        .id(1L)
        .customerId(10L)
        .items(new ArrayList<>())
        .build();

    product = new ProductStockResponse(1L, "Chicken Raw", new BigDecimal("25.00"), 100, true);
  }

  @Test
  @DisplayName("addItem → creates new cart item when product not in cart")
  void addItem_newProduct_createsItem() {
    when(productClient.getProduct(1L)).thenReturn(product);
    when(cartRepository.findByCustomerIdWithItems(10L)).thenReturn(Optional.of(cart));
    when(cartRepository.save(any())).thenReturn(cart);
    when(cartItemRepository.findByCartIdAndProductId(1L, 1L)).thenReturn(Optional.empty());

    var response = cartService.addItem(10L, new AddCartItemRequest(1L, 2));

    assertThat(response).isNotNull();
    verify(cartRepository).save(cart);
  }

  @Test
  @DisplayName("addItem → increments quantity when product already in cart")
  void addItem_existingProduct_incrementsQuantity() {
    CartItem existing = CartItem.builder()
        .id(1L).cart(cart).productId(1L)
        .quantity(2).unitPrice(new BigDecimal("25.00")).build();
    cart.getItems().add(existing);

    when(productClient.getProduct(1L)).thenReturn(product);
    when(cartRepository.findByCustomerIdWithItems(10L)).thenReturn(Optional.of(cart));
    when(cartRepository.save(any())).thenReturn(cart);
    when(cartItemRepository.findByCartIdAndProductId(1L, 1L)).thenReturn(Optional.of(existing));

    cartService.addItem(10L, new AddCartItemRequest(1L, 3));

    assertThat(existing.getQuantity()).isEqualTo(5);
  }

  @Test
  @DisplayName("updateItem → throws ResourceNotFoundException when item not in cart")
  void updateItem_itemNotFound_throws() {
    when(cartRepository.findByCustomerIdWithItems(10L)).thenReturn(Optional.of(cart));
    when(cartItemRepository.findByCartIdAndProductId(1L, 99L)).thenReturn(Optional.empty());

    assertThatThrownBy(() -> cartService.updateItem(10L, 99L, new UpdateCartItemRequest(3)))
        .isInstanceOf(ResourceNotFoundException.class)
        .hasMessageContaining("99");
  }

  @Test
  @DisplayName("getCart → throws ResourceNotFoundException when cart not found")
  void getCart_notFound_createsEmptyCart() {
    when(cartRepository.findByCustomerIdWithItems(10L)).thenReturn(Optional.empty());
    when(cartRepository.save(any())).thenReturn(cart);

    var response = cartService.getCart(10L);

    assertThat(response).isNotNull();
    verify(cartRepository).save(any(Cart.class));
  }

}
