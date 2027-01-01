package com.yash.ecommerce_backend.cart.controller;

import com.yash.ecommerce_backend.cart.dto.CartItemRequest;
import com.yash.ecommerce_backend.cart.dto.CartResponse;
import com.yash.ecommerce_backend.cart.service.CartService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/cart")
@RequiredArgsConstructor
public class CartController {

    private final CartService cartService;


    @PostMapping("/add")
    public ResponseEntity<CartResponse> addToCart(
            @Valid @RequestBody CartItemRequest request) {

        return ResponseEntity.ok(
                cartService.addToCart(request)
        );
    }


    @GetMapping
    public ResponseEntity<CartResponse> getCart() {

        return ResponseEntity.ok(
                cartService.getCart()
        );
    }


    @PutMapping("/update")
    public ResponseEntity<CartResponse> updateQuantity(
            @Valid @RequestBody CartItemRequest request) {

        return ResponseEntity.ok(
                cartService.updateQuantity(request)
        );
    }


    @DeleteMapping("/remove/{productId}")
    public ResponseEntity<CartResponse> removeFromCart(
            @PathVariable Long productId) {

        return ResponseEntity.ok(
                cartService.removeFromCart(productId)
        );
    }


    @DeleteMapping("/clear")
    public ResponseEntity<Void> clearCart() {

        cartService.clearCart();

        return ResponseEntity.noContent().build();
    }
}