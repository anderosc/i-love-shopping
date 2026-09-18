package com.backend.service;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class PaymentServiceFailureMappingTest {
    @Test
    void mapsInsufficientFundsFailure() {
        PaymentService.PaymentFailureDetails details = PaymentService.cardFailure("insufficient_funds", null, "Provider declined the card.");

        assertEquals("insufficient_funds", details.failureCode());
        assertEquals("The card does not have enough funds to complete the payment.", details.failureMessage());
    }

    @Test
    void mapsInvalidCardNumberFailure() {
        PaymentService.PaymentFailureDetails details = PaymentService.cardFailure("invalid_number", null, "Provider declined the card.");

        assertEquals("invalid_number", details.failureCode());
        assertEquals("The card number is invalid.", details.failureMessage());
    }

    @Test
    void mapsExpiredCardFailure() {
        PaymentService.PaymentFailureDetails details = PaymentService.cardFailure("expired_card", null, "Provider declined the card.");

        assertEquals("expired_card", details.failureCode());
        assertEquals("The card has expired.", details.failureMessage());
    }

    @Test
    void mapsGatewayTimeoutFailure() {
        PaymentService.PaymentFailureDetails details = PaymentService.gatewayTimeout(null);

        assertEquals("payment_gateway_timeout", details.failureCode());
        assertEquals("The payment gateway timed out while verifying the payment.", details.failureMessage());
    }
}
