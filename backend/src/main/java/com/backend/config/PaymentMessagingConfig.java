package com.backend.config;

import org.springframework.amqp.core.Queue;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class PaymentMessagingConfig {
    public static final String PAYMENT_STATUS_QUEUE = "payment.status";
    public static final String REFUND_REQUEST_QUEUE = "refund.request";

    @Bean
    Queue paymentStatusQueue() {
        return new Queue(PAYMENT_STATUS_QUEUE, true);
    }

    @Bean
    Queue refundRequestQueue() {
        return new Queue(REFUND_REQUEST_QUEUE, true);
    }
}
