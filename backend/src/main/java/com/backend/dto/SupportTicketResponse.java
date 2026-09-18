package com.backend.dto;

import java.time.LocalDateTime;

import com.backend.entity.SupportTicket;

public record SupportTicketResponse(
        Long id,
        String email,
        String subject,
        String message,
        String status,
        LocalDateTime createdAt) {

    public static SupportTicketResponse from(SupportTicket ticket) {
        return new SupportTicketResponse(
                ticket.getId(),
                ticket.getEmail(),
                ticket.getSubject(),
                ticket.getMessage(),
                ticket.getStatus().name(),
                ticket.getCreatedAt());
    }
}