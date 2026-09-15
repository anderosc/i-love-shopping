package com.backend.service;

import java.nio.charset.StandardCharsets;

import org.springframework.amqp.AmqpRejectAndDontRequeueException;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import com.backend.config.PaymentMessagingConfig;
import com.backend.dto.MailBody;
import com.backend.entity.Order;
import com.backend.entity.OrderItem;
import com.backend.entity.OrderStatus;
import com.backend.entity.OrderStatusHistory;
import com.backend.entity.Payment;
import com.backend.entity.PaymentProvider;
import com.backend.entity.PaymentStatus;
import com.backend.entity.Product;
import com.backend.repository.OrderItemRepository;
import com.backend.repository.OrderRepository;
import com.backend.repository.OrderStatusHistoryRepository;
import com.backend.repository.PaymentRepository;
import com.backend.repository.ProductRepository;

@Component
public class PaymentStatusConsumer {
    private final OrderRepository orderRepository;
    private final OrderItemRepository orderItemRepository;
    private final ProductRepository productRepository;
    private final PaymentRepository paymentRepository;
    private final OrderStatusHistoryRepository orderStatusHistoryRepository;
    private final org.springframework.context.ApplicationEventPublisher eventPublisher;

    public PaymentStatusConsumer(
            OrderRepository orderRepository,
            OrderItemRepository orderItemRepository,
            ProductRepository productRepository,
            PaymentRepository paymentRepository,
            OrderStatusHistoryRepository orderStatusHistoryRepository,
            org.springframework.context.ApplicationEventPublisher eventPublisher) {
        this.orderRepository = orderRepository;
        this.orderItemRepository = orderItemRepository;
        this.productRepository = productRepository;
        this.paymentRepository = paymentRepository;
        this.orderStatusHistoryRepository = orderStatusHistoryRepository;
        this.eventPublisher = eventPublisher;
    }

    @RabbitListener(queues = PaymentMessagingConfig.PAYMENT_STATUS_QUEUE)
    @Transactional
    public void consume(org.springframework.amqp.core.Message message) {
        PaymentStatusRequested paymentStatus = parse(message);
        Order order = orderRepository.findById(paymentStatus.orderId())
                .orElseThrow(() -> new AmqpRejectAndDontRequeueException("Order not found for payment status."));

        if (order.getStatus() != OrderStatus.PENDING_PAYMENT || paymentStatus.status() == PaymentStatus.PENDING) {
            return;
        }

        Payment payment = paymentRepository.findByProviderAndProviderPaymentId(
                        PaymentProvider.STRIPE, order.getPaymentReference())
                .orElseThrow(() -> new AmqpRejectAndDontRequeueException("Payment not found for order."));
        payment.setStatus(paymentStatus.status());
        payment.setProcessedAt(java.time.LocalDateTime.now());

        if (paymentStatus.status() == PaymentStatus.SUCCESSFUL) {
            for (OrderItem item : orderItemRepository.findByOrderIdOrderByIdAsc(order.getId())) {
                Product product = item.getProduct();
                if (product.getStockQuantity() < item.getQuantity()) {
                    transitionStatus(order, OrderStatus.PAYMENT_FAILED, "Payment failed because inventory is unavailable.");
                    payment.setStatus(PaymentStatus.FAILED);
                    payment.setFailureCode("inventory_unavailable");
                    payment.setFailureMessage("One or more order items are no longer in stock.");
                    orderRepository.save(order);
                    paymentRepository.save(payment);
                    eventPublisher.publishEvent(new OrderConfirmationEmailRequested(
                            MailBody.paymentFailed(order)));
                    return;
                }
            }

            for (OrderItem item : orderItemRepository.findByOrderIdOrderByIdAsc(order.getId())) {
                Product product = item.getProduct();
                product.setStockQuantity(product.getStockQuantity() - item.getQuantity());
                productRepository.save(product);
            }
            transitionStatus(order, OrderStatus.PAYMENT_SUCCESSFUL, "Payment processed successfully.");
            order.setPlacedAt(java.time.LocalDateTime.now());
            eventPublisher.publishEvent(new OrderConfirmationEmailRequested(
                    MailBody.orderConfirmation(order, orderItemRepository.findByOrderIdOrderByIdAsc(order.getId()))));
        } else {
            transitionStatus(order, OrderStatus.PAYMENT_FAILED, "Payment processing failed.");
            payment.setFailureCode("payment_failed");
            payment.setFailureMessage("The payment provider did not complete the payment.");
            eventPublisher.publishEvent(new OrderConfirmationEmailRequested(MailBody.paymentFailed(order)));
        }

        orderRepository.save(order);
        paymentRepository.save(payment);
    }

    private PaymentStatusRequested parse(org.springframework.amqp.core.Message message) {
        String[] values = new String(message.getBody(), StandardCharsets.UTF_8).split(":", 2);
        if (values.length != 2) {
            throw new AmqpRejectAndDontRequeueException("Invalid payment status message.");
        }
        try {
            return new PaymentStatusRequested(Long.parseLong(values[0]), PaymentStatus.valueOf(values[1]));
        } catch (IllegalArgumentException exception) {
            throw new AmqpRejectAndDontRequeueException("Invalid payment status message.", exception);
        }
    }

    private void transitionStatus(Order order, OrderStatus newStatus, String note) {
        OrderStatus oldStatus = order.getStatus();
        order.setStatus(newStatus);
        OrderStatusHistory history = new OrderStatusHistory();
        history.setOrder(order);
        history.setOldStatus(oldStatus);
        history.setNewStatus(newStatus);
        history.setNote(note);
        orderStatusHistoryRepository.save(history);
    }
}
