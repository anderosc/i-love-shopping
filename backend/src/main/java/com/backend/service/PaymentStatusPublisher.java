package com.backend.service;

import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.MessageDeliveryMode;
import org.springframework.amqp.core.MessageProperties;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

import com.backend.config.PaymentMessagingConfig;

@Component
public class PaymentStatusPublisher {
    private final RabbitTemplate rabbitTemplate;

    public PaymentStatusPublisher(RabbitTemplate rabbitTemplate) {
        this.rabbitTemplate = rabbitTemplate;
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void publish(PaymentStatusRequested event) {
        MessageProperties properties = new MessageProperties();
        properties.setDeliveryMode(MessageDeliveryMode.PERSISTENT);
        Message message = new Message(
                (event.orderId() + ":" + event.status().name()).getBytes(java.nio.charset.StandardCharsets.UTF_8),
                properties);
        rabbitTemplate.send(PaymentMessagingConfig.PAYMENT_STATUS_QUEUE, message);
    }
}
