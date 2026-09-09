package com.backend.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import com.backend.entity.Cart;

public record CartResponse(
        Long id,
        String currency,
        List<CartItemResponse> items,
        BigDecimal subtotal,
        LocalDateTime expiresAt) {

    public static CartResponse from(Cart cart, List<CartItemResponse> items) {
        BigDecimal subtotal = items.stream()
                .map(item -> item.productPrice().multiply(BigDecimal.valueOf(item.quantity())))
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        return new CartResponse(cart.getId(), cart.getCurrency(), items, subtotal, cart.getExpiresAt());
    }

    public static CartResponse empty(String currency) {
        return new CartResponse(null, currency, List.of(), BigDecimal.ZERO, null);
    }
}
