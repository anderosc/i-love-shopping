package com.backend.dto;

import java.util.UUID;

import com.backend.entity.AttributeOption;

public record AttributeOptionResponse(
        UUID id,
        UUID attributeId,
        String value,
        String slug,
        Integer sortOrder) {

    public static AttributeOptionResponse from(AttributeOption option) {
        return new AttributeOptionResponse(
                option.getId(),
                option.getAttribute().getId(),
                option.getValue(),
                option.getSlug(),
                option.getSortOrder());
    }
}
