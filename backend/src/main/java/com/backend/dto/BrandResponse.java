package com.backend.dto;

import java.time.LocalDateTime;

import com.backend.entity.Brand;

public record BrandResponse(
        Long id,
        String name,
        String slug,
        String description,
        String logoUrl,
        LocalDateTime createdAt,
        LocalDateTime updatedAt) {

    public static BrandResponse from(Brand brand) {
        return new BrandResponse(
                brand.getId(),
                brand.getName(),
                brand.getSlug(),
                brand.getDescription(),
                brand.getLogoUrl(),
                brand.getCreatedAt(),
                brand.getUpdatedAt());
    }
}
