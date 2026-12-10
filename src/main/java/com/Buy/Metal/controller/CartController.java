
package com.Buy.Metal.controller;

import com.Buy.Metal.Dto.CartRequest;
import com.Buy.Metal.Dto.CartResponse;
import com.Buy.Metal.Service.CartService;

import jakarta.validation.Valid;

import lombok.RequiredArgsConstructor;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;

@RestController
@RequestMapping("/api/cart")
@RequiredArgsConstructor
public class CartController {

    private final CartService cartService;
    @PostMapping("/add")
    public ResponseEntity<CartResponse> addToCart(
            @Valid @RequestBody CartRequest request) {

        return ResponseEntity.ok(cartService.addToCart(request));
    }

    @GetMapping("/my-cart")
    public ResponseEntity<CartResponse> getMyCart() {

        return ResponseEntity.ok(cartService.getMyCart());
    }

    @PutMapping("/update/{itemId}")
    public ResponseEntity<CartResponse> updateCartItem(@PathVariable Long itemId, @RequestParam BigDecimal grams) {

        return ResponseEntity.ok(cartService.updateCartItem(itemId, grams));
    }

    @DeleteMapping("/remove/{itemId}")
    public ResponseEntity<CartResponse> removeCartItem(@PathVariable Long itemId) {

        return ResponseEntity.ok(cartService.removeCartItem(itemId));
    }

    @DeleteMapping("/clear")
    public ResponseEntity<String> clearCart() {

        cartService.clearCart();
        return ResponseEntity.ok("Cart cleared successfully");
    }
}

