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
import com.backend.entity.Refund;
import com.backend.entity.RefundStatus;
import com.backend.repository.OrderItemRepository;
import com.backend.repository.OrderRepository;
import com.backend.repository.OrderStatusHistoryRepository;
import com.backend.repository.PaymentRepository;
import com.backend.repository.ProductRepository;
import com.backend.repository.RefundRepository;
import com.backend.service.cart.CartService;

@Component
public class PaymentStatusConsumer {
    private final OrderRepository orderRepository;
    private final OrderItemRepository orderItemRepository;
    private final ProductRepository productRepository;
    private final PaymentRepository paymentRepository;
    private final OrderStatusHistoryRepository orderStatusHistoryRepository;
    private final RefundRepository refundRepository;
    private final CartService cartService;
    private final org.springframework.context.ApplicationEventPublisher eventPublisher;

    public PaymentStatusConsumer(
            OrderRepository orderRepository,
            OrderItemRepository orderItemRepository,
            ProductRepository productRepository,
            PaymentRepository paymentRepository,
            OrderStatusHistoryRepository orderStatusHistoryRepository,
            RefundRepository refundRepository,
            CartService cartService,
            org.springframework.context.ApplicationEventPublisher eventPublisher) {
        this.orderRepository = orderRepository;
        this.orderItemRepository = orderItemRepository;
        this.productRepository = productRepository;
        this.paymentRepository = paymentRepository;
        this.orderStatusHistoryRepository = orderStatusHistoryRepository;
        this.refundRepository = refundRepository;
        this.cartService = cartService;
        this.eventPublisher = eventPublisher;
    }

    @RabbitListener(queues = PaymentMessagingConfig.PAYMENT_STATUS_QUEUE)
    @Transactional
    public void consume(org.springframework.amqp.core.Message message) {
        PaymentStatusRequested paymentStatus = parse(message);
        Order order = orderRepository.findById(paymentStatus.orderId())
                .orElseThrow(() -> new AmqpRejectAndDontRequeueException("Order not found for payment status."));
        if (paymentStatus.status() == PaymentStatus.PENDING) {
            return;
        }

        if (order.getStatus() != OrderStatus.PENDING_PAYMENT && order.getStatus() != OrderStatus.CANCELED) {
            return;
        }

        Payment payment = paymentRepository.findByProviderAndProviderPaymentId(
                        PaymentProvider.STRIPE, order.getPaymentReference())
                .orElseThrow(() -> new AmqpRejectAndDontRequeueException("Payment not found for order."));
        payment.setStatus(paymentStatus.status());
        payment.setProcessedAt(java.time.LocalDateTime.now());

        if (order.getStatus() == OrderStatus.CANCELED) {
            if (paymentStatus.status() == PaymentStatus.SUCCESSFUL && !refundRepository.existsByOrderId(order.getId())) {
                Refund refund = new Refund();
                refund.setOrder(order);
                refund.setPayment(payment);
                refund.setAmount(order.getTotal());
                refund.setReason("Order was canceled before the payment finished processing.");
                refund.setStatus(RefundStatus.PENDING);
                refundRepository.save(refund);
                transitionStatus(order, OrderStatus.REFUND_PENDING, "Payment completed after cancellation. Refund requested.");
                orderRepository.save(order);
                paymentRepository.save(payment);
                eventPublisher.publishEvent(new RefundRequested(order.getId(), refund.getId()));
            } else {
                orderRepository.save(order);
                paymentRepository.save(payment);
            }
            return;
        }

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
            cartService.clearUserCart(order.getUser());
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
