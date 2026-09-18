package com.backend.dto;

import java.time.LocalDateTime;
import java.util.UUID;

import com.backend.entity.ProductImage;

public record ProductImageResponse(
        Long id,
        Long productId,
        String imageUrl,
    String thumbnailUrl,
    String mediumUrl,
    String largeUrl,
        String altText,
        Integer sortOrder,
        boolean primaryImage,
        LocalDateTime createdAt) {

    public static ProductImageResponse from(ProductImage image) {
        return new ProductImageResponse(
                image.getId(),
                image.getProduct().getId(),
                image.getImageUrl(),
                image.getThumbnailUrl() == null ? image.getImageUrl() : image.getThumbnailUrl(),
                image.getMediumUrl() == null ? image.getImageUrl() : image.getMediumUrl(),
                image.getLargeUrl() == null ? image.getImageUrl() : image.getLargeUrl(),
                image.getAltText(),
                image.getSortOrder(),
                image.isPrimaryImage(),
                image.getCreatedAt());
    }
}
