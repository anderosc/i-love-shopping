package com.backend.service;

import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.List;

import org.springframework.amqp.AmqpRejectAndDontRequeueException;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import com.backend.config.PaymentMessagingConfig;
import com.backend.dto.MailBody;
import com.backend.entity.Order;
import com.backend.entity.OrderItem;
import com.backend.entity.OrderStatus;
import com.backend.entity.OrderStatusHistory;
import com.backend.entity.Payment;
import com.backend.entity.PaymentStatus;
import com.backend.entity.Product;
import com.backend.entity.Refund;
import com.backend.entity.RefundStatus;
import com.backend.repository.OrderItemRepository;
import com.backend.repository.OrderRepository;
import com.backend.repository.OrderStatusHistoryRepository;
import com.backend.repository.ProductRepository;
import com.backend.repository.RefundRepository;

@Component
public class RefundProcessor {
    private final RefundRepository refundRepository;
    private final OrderRepository orderRepository;
    private final OrderItemRepository orderItemRepository;
    private final ProductRepository productRepository;
    private final OrderStatusHistoryRepository orderStatusHistoryRepository;
    private final PaymentService paymentService;
    private final ApplicationEventPublisher eventPublisher;

    public RefundProcessor(
            RefundRepository refundRepository,
            OrderRepository orderRepository,
            OrderItemRepository orderItemRepository,
            ProductRepository productRepository,
            OrderStatusHistoryRepository orderStatusHistoryRepository,
            PaymentService paymentService,
            ApplicationEventPublisher eventPublisher) {
        this.refundRepository = refundRepository;
        this.orderRepository = orderRepository;
        this.orderItemRepository = orderItemRepository;
        this.productRepository = productRepository;
        this.orderStatusHistoryRepository = orderStatusHistoryRepository;
        this.paymentService = paymentService;
        this.eventPublisher = eventPublisher;
    }

    @RabbitListener(queues = PaymentMessagingConfig.REFUND_REQUEST_QUEUE)
    @Transactional
    public void consume(org.springframework.amqp.core.Message message) {
        processRequested(parse(message));
    }

    @Transactional
    public void processRequested(RefundRequested refundRequest) {
        Refund refund = refundRepository.findByIdAndOrderId(refundRequest.refundId(), refundRequest.orderId())
                .orElseThrow(() -> new AmqpRejectAndDontRequeueException("Refund not found."));
        if (refund.getStatus() != RefundStatus.PENDING) {
            return;
        }

        Order order = refund.getOrder();
        Payment payment = refund.getPayment();
        List<OrderItem> orderItems = orderItemRepository.findByOrderIdOrderByIdAsc(order.getId());

        try {
            String providerRefundId = paymentService.refundPayment(payment, refund.getAmount(), refund.getReason());
            refund.setProviderRefundId(providerRefundId);
            refund.setStatus(RefundStatus.SUCCESSFUL);
            refund.setProcessedAt(LocalDateTime.now());
            payment.setStatus(refund.getAmount().compareTo(payment.getAmount()) < 0
                    ? PaymentStatus.PARTIALLY_REFUNDED
                    : PaymentStatus.REFUNDED);
            payment.setProcessedAt(LocalDateTime.now());

            for (OrderItem orderItem : orderItems) {
                Product product = orderItem.getProduct();
                product.setStockQuantity(product.getStockQuantity() + orderItem.getQuantity());
                productRepository.save(product);
            }

            transitionStatus(order, OrderStatus.REFUNDED, "Refund completed.");
            if (order.getCancelledAt() == null) {
                order.setCancelledAt(LocalDateTime.now());
            }
            orderRepository.save(order);
            eventPublisher.publishEvent(new OrderConfirmationEmailRequested(MailBody.refundConfirmation(order, refund)));
        } catch (RuntimeException exception) {
            refund.setStatus(RefundStatus.FAILED);
            refund.setProcessedAt(LocalDateTime.now());
        } finally {
            refundRepository.save(refund);
        }
    }

    private RefundRequested parse(org.springframework.amqp.core.Message message) {
        String[] values = new String(message.getBody(), StandardCharsets.UTF_8).split(":", 2);
        if (values.length != 2) {
            throw new AmqpRejectAndDontRequeueException("Invalid refund request message.");
        }
        try {
            return new RefundRequested(Long.parseLong(values[0]), Long.parseLong(values[1]));
        } catch (IllegalArgumentException exception) {
            throw new AmqpRejectAndDontRequeueException("Invalid refund request message.", exception);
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
