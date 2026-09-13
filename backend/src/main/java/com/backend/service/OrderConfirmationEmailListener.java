package com.backend.service;

import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@Component
public class OrderConfirmationEmailListener {
    private final EmailService emailService;

    public OrderConfirmationEmailListener(EmailService emailService) {
        this.emailService = emailService;
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void send(OrderConfirmationEmailRequested event) {
        emailService.sendSimpleMessage(event.mailBody());
    }
}
