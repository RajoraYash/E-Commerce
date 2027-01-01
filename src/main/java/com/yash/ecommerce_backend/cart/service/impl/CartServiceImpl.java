package com.yash.ecommerce_backend.cart.service.impl;

import com.yash.ecommerce_backend.cart.dto.*;
import com.yash.ecommerce_backend.cart.entity.Cart;
import com.yash.ecommerce_backend.cart.entity.CartItem;
import com.yash.ecommerce_backend.cart.repository.CartRepository;
import com.yash.ecommerce_backend.cart.service.CartService;
import com.yash.ecommerce_backend.product.entity.Product;
import com.yash.ecommerce_backend.product.repository.ProductRepository;
import com.yash.ecommerce_backend.user.entity.User;
import com.yash.ecommerce_backend.user.repository.UserRepository;

import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import lombok.RequiredArgsConstructor;

import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional
public class CartServiceImpl implements CartService {

    private final CartRepository cartRepository;
    private final ProductRepository productRepository;
    private final UserRepository userRepository;
    private final EntityManager entityManager;


    // Get currently authenticated customer
    private User getCurrentUser() {

        String email = SecurityContextHolder.getContext()
                .getAuthentication()
                .getName();

        User user = userRepository.findByEmail(email)
                .orElseThrow(() ->
                        new ResponseStatusException(
                                HttpStatus.NOT_FOUND,
                                "User not found"
                        ));

        if (!"CUSTOMER".equals(user.getRole().name())) {
            throw new AccessDeniedException(
                    "Only customers can manage a cart"
            );
        }

        return user;
    }


    // Fetch existing cart or create a new cart
    private Cart getOrCreateCart() {

        User user = getCurrentUser();

        entityManager.lock(
                user,
                LockModeType.PESSIMISTIC_WRITE
        );

        return cartRepository.findByUserId(user.getId())
                .orElseGet(() -> {

                    Cart cart = new Cart();

                    cart.setUser(user);

                    return cartRepository.save(cart);
                });
    }


    // Add product to cart
    @Override
    public CartResponse addToCart(CartItemRequest request) {

        Cart cart = getOrCreateCart();

        Product product = productRepository
                .findById(request.getProductId())
                .orElseThrow(() ->
                        new ResponseStatusException(
                                HttpStatus.NOT_FOUND,
                                "Product not found"
                        ));

        for (CartItem item : cart.getItems()) {

            if (item.getProduct().getId()
                    .equals(product.getId())) {

                long newQuantity = (long) item.getQuantity()
                        + request.getQuantity();

                if (newQuantity > Integer.MAX_VALUE) {
                    throw new ResponseStatusException(
                            HttpStatus.BAD_REQUEST,
                            "Quantity is too large"
                    );
                }

                item.setQuantity((int) newQuantity);

                return mapToResponse(
                        cartRepository.saveAndFlush(cart)
                );
            }
        }

        CartItem cartItem = new CartItem();

        cartItem.setCart(cart);
        cartItem.setProduct(product);
        cartItem.setQuantity(request.getQuantity());

        cart.getItems().add(cartItem);

        return mapToResponse(
                cartRepository.saveAndFlush(cart)
        );
    }


    // Get customer cart
    @Override
    public CartResponse getCart() {

        return mapToResponse(getOrCreateCart());
    }


    // Update product quantity
    @Override
    public CartResponse updateQuantity(
            CartItemRequest request) {

        Cart cart = getOrCreateCart();

        for (CartItem item : cart.getItems()) {

            if (item.getProduct().getId()
                    .equals(request.getProductId())) {

                item.setQuantity(request.getQuantity());

                return mapToResponse(
                        cartRepository.saveAndFlush(cart)
                );
            }
        }

        throw new ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "Product not found in cart"
        );
    }


    // Remove product from cart
    @Override
    public CartResponse removeFromCart(Long productId) {

        Cart cart = getOrCreateCart();

        boolean removed = cart.getItems().removeIf(
                item -> item.getProduct().getId()
                        .equals(productId)
        );

        if (!removed) {

            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Product not found in cart"
            );
        }

        return mapToResponse(
                cartRepository.saveAndFlush(cart)
        );
    }


    // Clear entire cart
    @Override
    public void clearCart() {

        Cart cart = getOrCreateCart();

        cart.getItems().clear();

        cartRepository.saveAndFlush(cart);
    }


    // Convert Cart entity into CartResponse DTO
    private CartResponse mapToResponse(Cart cart) {

        CartResponse response = new CartResponse();

        response.setCartId(cart.getId());
        response.setUserId(cart.getUser().getId());

        List<CartItemResponse> items = new ArrayList<>();

        BigDecimal totalPrice = BigDecimal.ZERO;

        for (CartItem item : cart.getItems()) {

            CartItemResponse itemResponse =
                    new CartItemResponse();

            BigDecimal price = new BigDecimal(
                    item.getProduct().getPrice().toString()
            );

            BigDecimal subtotal = price.multiply(
                    BigDecimal.valueOf(item.getQuantity())
            );

            itemResponse.setId(item.getId());

            itemResponse.setProductId(
                    item.getProduct().getId()
            );

            itemResponse.setProductName(
                    item.getProduct().getName()
            );

            itemResponse.setPrice(price);

            itemResponse.setQuantity(
                    item.getQuantity()
            );

            itemResponse.setSubtotal(subtotal);

            totalPrice = totalPrice.add(subtotal);

            items.add(itemResponse);
        }

        response.setItems(items);
        response.setTotalPrice(totalPrice);

        return response;
    }
}