package com.backend.dto;

import java.util.List;

import com.backend.entity.AttributeType;

public record AttributeRequest(
        String name,
        String slug,
        AttributeType type,
        String unit,
        Boolean filterable,
        Boolean required,
        List<AttributeOptionRequest> options) {
}
