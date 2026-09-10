package com.backend.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import com.backend.entity.CartItem;

public record CartItemResponse(
        Long id,
        Long productId,
        String productName,
        String productSlug,
        BigDecimal productPrice,
        String productImageUrl,
        Integer quantity,
        Integer stockQuantity,
        LocalDateTime createdAt,
        LocalDateTime updatedAt) {

    public static CartItemResponse from(CartItem cartItem, String productImageUrl) {
        return new CartItemResponse(
                cartItem.getId(),
                cartItem.getProduct().getId(),
                cartItem.getProduct().getName(),
                cartItem.getProduct().getSlug(),
                cartItem.getProduct().getPrice(),
                productImageUrl,
                cartItem.getQuantity(),
                cartItem.getProduct().getStockQuantity(),
                cartItem.getCreatedAt(),
                cartItem.getUpdatedAt());
    }
}
