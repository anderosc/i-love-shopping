package com.backend.dto;

public record SupportTicketRequest(
        String email,
        String subject,
        String message) {
}