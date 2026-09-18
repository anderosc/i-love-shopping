package com.backend.service;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

import org.junit.jupiter.api.Test;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.rabbit.core.RabbitTemplate;

import com.backend.config.PaymentMessagingConfig;
import com.backend.entity.PaymentStatus;

class PaymentStatusPublisherTest {
    @Test
    void publishesPaymentStatusToQueue() {
        RabbitTemplate rabbitTemplate = mock(RabbitTemplate.class);
        PaymentStatusPublisher publisher = new PaymentStatusPublisher(rabbitTemplate);
        PaymentStatusRequested event = new PaymentStatusRequested(15L, PaymentStatus.SUCCESSFUL);

        publisher.publish(event);

        var messageCaptor = org.mockito.ArgumentCaptor.forClass(Message.class);
        verify(rabbitTemplate).send(eq(PaymentMessagingConfig.PAYMENT_STATUS_QUEUE), messageCaptor.capture());
        Message message = messageCaptor.getValue();
        assertArrayEquals("15:SUCCESSFUL".getBytes(java.nio.charset.StandardCharsets.UTF_8), message.getBody());
        assertEquals(org.springframework.amqp.core.MessageDeliveryMode.PERSISTENT,
                message.getMessageProperties().getDeliveryMode());
    }
}
