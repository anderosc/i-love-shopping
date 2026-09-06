package com.backend.dto;

import java.util.UUID;

public record CategoryRequest(
        UUID parentId,
        String name,
        String slug,
        String description,
        Boolean active) {
}
