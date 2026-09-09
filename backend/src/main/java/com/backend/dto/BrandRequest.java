package com.backend.dto;

public record BrandRequest(
        String name,
        String slug,
        String description,
        String logoUrl) {
}
