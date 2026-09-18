package com.backend.dto;

import java.time.LocalDateTime;
import java.util.List;

import com.backend.entity.User;

public record AdminUserResponse(
        Long id,
        String email,
        String firstName,
        String lastName,
        boolean enabled,
        List<String> roles,
        LocalDateTime createdAt,
        LocalDateTime updatedAt) {

    public static AdminUserResponse from(User user) {
        return new AdminUserResponse(
                user.getId(),
                user.getEmail(),
                user.getFirstName(),
                user.getLastName(),
                user.isEnabled(),
                user.getRoles().stream().map(role -> role.getName()).sorted().toList(),
                user.getCreatedAt(),
                user.getUpdatedAt());
    }
}