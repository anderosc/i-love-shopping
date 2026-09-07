package com.backend.dto;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

import com.backend.entity.Attribute;
import com.backend.entity.AttributeType;

public record AttributeResponse(
        UUID id,
        String name,
        String slug,
        AttributeType type,
        String unit,
        boolean filterable,
        boolean required,
        List<AttributeOptionResponse> options,
        LocalDateTime createdAt,
        LocalDateTime updatedAt) {

    public static AttributeResponse from(Attribute attribute) {
        List<AttributeOptionResponse> options = attribute.getOptions() == null
                ? List.of()
                : attribute.getOptions().stream().map(AttributeOptionResponse::from).toList();

        return new AttributeResponse(
                attribute.getId(),
                attribute.getName(),
                attribute.getSlug(),
                attribute.getType(),
                attribute.getUnit(),
                attribute.isFilterable(),
                attribute.isRequired(),
                options,
                attribute.getCreatedAt(),
                attribute.getUpdatedAt());
    }
}
