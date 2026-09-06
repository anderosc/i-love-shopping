package com.backend.dto;

import java.time.LocalDateTime;
import java.util.UUID;

import com.backend.entity.ProductImage;

public record ProductImageResponse(
        UUID id,
        UUID productId,
        String imageUrl,
        String altText,
        Integer sortOrder,
        boolean primaryImage,
        LocalDateTime createdAt) {

    public static ProductImageResponse from(ProductImage image) {
        return new ProductImageResponse(
                image.getId(),
                image.getProduct().getId(),
                image.getImageUrl(),
                image.getAltText(),
                image.getSortOrder(),
                image.isPrimaryImage(),
                image.getCreatedAt());
    }
}
