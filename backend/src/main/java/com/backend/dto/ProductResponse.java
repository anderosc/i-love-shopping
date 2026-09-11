package com.backend.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

import com.backend.entity.Product;

public record ProductResponse(
        Long id,
        Long categoryId,
        UUID brandId,
        String brand,
        String name,
        String slug,
        String sku,
        String description,
        BigDecimal price,
        BigDecimal rating,
        Integer stockQuantity,
        BigDecimal weightKg,
        BigDecimal weightLb,
        BigDecimal lengthCm,
        BigDecimal widthCm,
        BigDecimal heightCm,
        BigDecimal lengthIn,
        BigDecimal widthIn,
        BigDecimal heightIn,
        boolean active,
        LocalDateTime createdAt,
        LocalDateTime updatedAt) {

    public static ProductResponse from(Product product) {
        return new ProductResponse(
                product.getId(),
                product.getCategory().getId(),
                product.getBrandId(),
                product.getBrand(),
                product.getName(),
                product.getSlug(),
                product.getSku(),
                product.getDescription(),
                product.getPrice(),
                product.getRating(),
                product.getStockQuantity(),
                product.getWeightKg(),
                product.getWeightLb(),
                product.getLengthCm(),
                product.getWidthCm(),
                product.getHeightCm(),
                product.getLengthIn(),
                product.getWidthIn(),
                product.getHeightIn(),
                product.isActive(),
                product.getCreatedAt(),
                product.getUpdatedAt());
    }
}
