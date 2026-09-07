package com.backend.dto;

public record CategoryRequest(
        Long parentId,
        String name,
        String slug,
        String description,
        Boolean active) {
}
