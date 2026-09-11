package com.backend.dto;

import java.math.BigDecimal;
import java.util.UUID;

public record ProductRequest(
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
        Boolean active) {
}
