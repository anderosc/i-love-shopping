package com.backend.service;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

import org.junit.jupiter.api.Test;

import com.backend.dto.MailBody;

class OrderConfirmationEmailListenerTest {
    @Test
    void forwardsMailBodyToEmailService() {
        EmailService emailService = mock(EmailService.class);
        OrderConfirmationEmailListener listener = new OrderConfirmationEmailListener(emailService);
        MailBody mailBody = MailBody.builder()
                .to("customer@example.com")
                .subject("Order update")
                .text("Your order has changed.")
                .html(true)
                .build();

        listener.send(new OrderConfirmationEmailRequested(mailBody));

        verify(emailService).sendSimpleMessage(mailBody);
    }
}
