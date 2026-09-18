package com.backend.controller;

import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.backend.dto.SupportTicketRequest;
import com.backend.dto.SupportTicketResponse;
import com.backend.service.SupportService;

@RestController
@RequestMapping("/api/support")
public class SupportController {
    private final SupportService supportService;

    public SupportController(SupportService supportService) {
        this.supportService = supportService;
    }

    @PostMapping("/contact")
    public SupportTicketResponse submitTicket(@RequestBody SupportTicketRequest request, Authentication authentication) {
        return supportService.submitTicket(request, authentication);
    }
}