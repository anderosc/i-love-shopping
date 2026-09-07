package com.backend.dto;

public record AttributeOptionRequest(
        String value,
        String slug,
        Integer sortOrder) {
}
