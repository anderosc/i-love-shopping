package com.backend.service;

import org.springframework.amqp.AmqpException;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.MessageDeliveryMode;
import org.springframework.amqp.core.MessageProperties;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

import com.backend.config.PaymentMessagingConfig;

@Component
public class RefundRequestPublisher {
    private final RabbitTemplate rabbitTemplate;
    private final RefundProcessor refundProcessor;

    public RefundRequestPublisher(RabbitTemplate rabbitTemplate, RefundProcessor refundProcessor) {
        this.rabbitTemplate = rabbitTemplate;
        this.refundProcessor = refundProcessor;
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void publish(RefundRequested event) {
        MessageProperties properties = new MessageProperties();
        properties.setDeliveryMode(MessageDeliveryMode.PERSISTENT);
        Message message = new Message(
                (event.orderId() + ":" + event.refundId()).getBytes(java.nio.charset.StandardCharsets.UTF_8),
                properties);
        try {
            rabbitTemplate.send(PaymentMessagingConfig.REFUND_REQUEST_QUEUE, message);
        } catch (AmqpException exception) {
            refundProcessor.processRequested(event);
        }
    }
}
