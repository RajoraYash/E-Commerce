package com.yash.ecommerce_backend.cart.service;

import com.yash.ecommerce_backend.cart.dto.CartItemRequest;
import com.yash.ecommerce_backend.cart.dto.CartResponse;

public interface CartService {

    CartResponse addToCart(CartItemRequest request);

    CartResponse getCart();

    CartResponse updateQuantity(CartItemRequest request);

    CartResponse removeFromCart(Long productId);

    void clearCart();
}