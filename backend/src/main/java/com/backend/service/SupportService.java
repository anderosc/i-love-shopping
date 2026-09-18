package com.backend.service;

import java.util.Locale;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.core.oidc.user.OidcUser;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.backend.dto.MailBody;
import com.backend.dto.SupportTicketRequest;
import com.backend.dto.SupportTicketResponse;
import com.backend.entity.SupportTicket;
import com.backend.entity.User;
import com.backend.repository.SupportTicketRepository;
import com.backend.repository.UserRepository;

@Service
public class SupportService {
    private final SupportTicketRepository supportTicketRepository;
    private final UserRepository userRepository;
    private final EmailService emailService;
    private final String supportRecipient;

    public SupportService(
            SupportTicketRepository supportTicketRepository,
            UserRepository userRepository,
            EmailService emailService,
            @Value("${spring.mail.username}") String supportRecipient) {
        this.supportTicketRepository = supportTicketRepository;
        this.userRepository = userRepository;
        this.emailService = emailService;
        this.supportRecipient = supportRecipient;
    }

    @Transactional
    public SupportTicketResponse submitTicket(SupportTicketRequest request, Authentication authentication) {
        validate(request);

        SupportTicket ticket = new SupportTicket();
        ticket.setUser(resolveUser(authentication));
        ticket.setEmail(request.email().trim().toLowerCase(Locale.ROOT));
        ticket.setSubject(request.subject().trim());
        ticket.setMessage(request.message().trim());

        SupportTicket saved = supportTicketRepository.save(ticket);
        emailService.sendSimpleMessage(new MailBody(
                supportRecipient,
                "Support request: " + saved.getSubject(),
                buildEmailBody(saved),
                false));
        return SupportTicketResponse.from(saved);
    }

    private void validate(SupportTicketRequest request) {
        if (request == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Support request is required.");
        }
        if (request.email() == null || request.email().isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Email is required.");
        }
        String normalizedEmail = request.email().trim().toLowerCase(Locale.ROOT);
        if (!normalizedEmail.matches("^[\\w-.]+@([\\w-]+\\.)+[\\w-]{2,}$")) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Enter a valid email address.");
        }
        if (request.subject() == null || request.subject().trim().isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Subject is required.");
        }
        if (request.message() == null || request.message().trim().isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Message is required.");
        }
    }

    private String buildEmailBody(SupportTicket ticket) {
        String userLine = ticket.getUser() == null ? "Guest submission" : "User ID: " + ticket.getUser().getId();
        return "Support ticket received\n\n"
                + "Ticket ID: " + ticket.getId() + "\n"
                + userLine + "\n"
                + "From: " + ticket.getEmail() + "\n"
                + "Subject: " + ticket.getSubject() + "\n\n"
                + ticket.getMessage();
    }

    private User resolveUser(Authentication authentication) {
        if (authentication == null
                || !authentication.isAuthenticated()
                || authentication instanceof AnonymousAuthenticationToken) {
            return null;
        }
        if (authentication.getPrincipal() instanceof OidcUser oidcUser) {
            return userRepository
                    .findByProviderAndProviderSubject("google", oidcUser.getSubject())
                    .or(() -> userRepository.findByEmail(oidcUser.getEmail()))
                    .orElse(null);
        }
        return userRepository.findByEmail(authentication.getName()).orElse(null);
    }
}