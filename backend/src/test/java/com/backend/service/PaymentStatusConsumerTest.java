package com.backend.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.MessageProperties;
import org.springframework.context.ApplicationEventPublisher;

import com.backend.entity.Order;
import com.backend.entity.OrderItem;
import com.backend.entity.OrderStatus;
import com.backend.entity.Payment;
import com.backend.entity.PaymentProvider;
import com.backend.entity.PaymentStatus;
import com.backend.entity.Product;
import com.backend.entity.User;
import com.backend.repository.OrderItemRepository;
import com.backend.repository.OrderRepository;
import com.backend.repository.OrderStatusHistoryRepository;
import com.backend.repository.PaymentRepository;
import com.backend.repository.ProductRepository;
import com.backend.repository.RefundRepository;
import com.backend.service.cart.CartService;

class PaymentStatusConsumerTest {
    private OrderRepository orderRepository;
    private OrderItemRepository orderItemRepository;
    private ProductRepository productRepository;
    private PaymentRepository paymentRepository;
    private OrderStatusHistoryRepository orderStatusHistoryRepository;
    private RefundRepository refundRepository;
    private CartService cartService;
    private ApplicationEventPublisher eventPublisher;
    private PaymentStatusConsumer consumer;

    @BeforeEach
    void setUp() {
        orderRepository = mock(OrderRepository.class);
        orderItemRepository = mock(OrderItemRepository.class);
        productRepository = mock(ProductRepository.class);
        paymentRepository = mock(PaymentRepository.class);
        orderStatusHistoryRepository = mock(OrderStatusHistoryRepository.class);
        refundRepository = mock(RefundRepository.class);
        cartService = mock(CartService.class);
        eventPublisher = mock(ApplicationEventPublisher.class);
        consumer = new PaymentStatusConsumer(
                orderRepository,
                orderItemRepository,
                productRepository,
                paymentRepository,
                orderStatusHistoryRepository,
                refundRepository,
                cartService,
                eventPublisher);
    }

    @Test
    void successfulPaymentUpdatesStockAndCompletesOrder() {
        User user = user(9L, "shopper@example.com");
        Order order = order(7L, user, OrderStatus.PENDING_PAYMENT);
        Product product = product(3L, "Notebook", 5);
        OrderItem item = orderItem(order, product, 2);
        Payment payment = payment(order, "pi_123", PaymentStatus.PENDING);

        when(orderRepository.findById(7L)).thenReturn(Optional.of(order));
        when(paymentRepository.findTopByOrderIdOrderByCreatedAtDesc(7L)).thenReturn(Optional.of(payment));
        when(orderItemRepository.findByOrderIdOrderByIdAsc(7L)).thenReturn(List.of(item));
        when(productRepository.findAllByIdInOrderByIdAscForUpdate(List.of(3L))).thenReturn(List.of(product));
        when(orderRepository.save(any(Order.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(paymentRepository.save(any(Payment.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(productRepository.save(any(Product.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(orderStatusHistoryRepository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));

        consumer.consume(message(7L, PaymentStatus.SUCCESSFUL));

        assertEquals(OrderStatus.PAYMENT_SUCCESSFUL, order.getStatus());
        assertEquals(PaymentStatus.SUCCESSFUL, payment.getStatus());
        assertEquals(3, product.getStockQuantity());
        assertEquals(1, productRepository.saveCalls());
        verify(cartService).clearUserCart(user);
        verify(eventPublisher, atLeastOnce()).publishEvent(any(OrderConfirmationEmailRequested.class));
    }

    @Test
    void failedInventoryCheckMarksPaymentAsFailedAndSendsFailureEmail() {
        User user = user(9L, "shopper@example.com");
        Order order = order(8L, user, OrderStatus.PENDING_PAYMENT);
        Product product = product(3L, "Notebook", 1);
        OrderItem item = orderItem(order, product, 2);
        Payment payment = payment(order, "pi_123", PaymentStatus.PENDING);

        when(orderRepository.findById(8L)).thenReturn(Optional.of(order));
        when(paymentRepository.findTopByOrderIdOrderByCreatedAtDesc(8L)).thenReturn(Optional.of(payment));
        when(orderItemRepository.findByOrderIdOrderByIdAsc(8L)).thenReturn(List.of(item));
        when(productRepository.findAllByIdInOrderByIdAscForUpdate(List.of(3L))).thenReturn(List.of(product));
        when(orderRepository.save(any(Order.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(paymentRepository.save(any(Payment.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(orderStatusHistoryRepository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));

        consumer.consume(message(8L, PaymentStatus.SUCCESSFUL));

        assertEquals(OrderStatus.PAYMENT_FAILED, order.getStatus());
        assertEquals(PaymentStatus.FAILED, payment.getStatus());
        assertEquals("inventory_unavailable", payment.getFailureCode());
        verify(productRepository, never()).save(any(Product.class));
        verify(eventPublisher, atLeastOnce()).publishEvent(any(OrderConfirmationEmailRequested.class));
    }

    private Message message(Long orderId, PaymentStatus status) {
        String payload = orderId + ":" + status.name();
        return new Message(payload.getBytes(java.nio.charset.StandardCharsets.UTF_8), new MessageProperties());
    }

    private User user(Long id, String email) {
        User user = new User();
        user.setId(id);
        user.setEmail(email);
        return user;
    }

    private Order order(Long id, User user, OrderStatus status) {
        Order order = new Order();
        order.setId(id);
        order.setUser(user);
        order.setStatus(status);
        order.setOrderNumber("ORD-" + id);
        order.setCurrency("EUR");
        order.setTotal(new BigDecimal("12.50"));
        order.setSubtotal(new BigDecimal("12.50"));
        order.setCreatedAt(LocalDateTime.now());
        order.setUpdatedAt(LocalDateTime.now());
        order.setContactEmail(user.getEmail());
        order.setShippingFirstName("Jane");
        order.setShippingLastName("Doe");
        order.setShippingAddressLine1("123 Main St");
        order.setShippingCity("New York");
        order.setShippingPostalCode("10001");
        order.setShippingCountryCode("US");
        order.setPaymentMethod("card");
        order.setPaymentReference("pi_123");
        return order;
    }

    private Product product(Long id, int stockQuantity) {
        Product product = new Product();
        product.setId(id);
        product.setName("Notebook");
        product.setSlug("notebook");
        product.setPrice(new BigDecimal("4.99"));
        product.setStockQuantity(stockQuantity);
        return product;
    }

    private OrderItem orderItem(Order order, Product product, int quantity) {
        OrderItem item = new OrderItem();
        item.setOrder(order);
        item.setProduct(product);
        item.setProductName(product.getName());
        item.setSku("SKU-1");
        item.setUnitPrice(product.getPrice());
        item.setQuantity(quantity);
        item.setLineTotal(product.getPrice().multiply(BigDecimal.valueOf(quantity)));
        return item;
    }

    private Payment payment(Order order, String providerPaymentId, PaymentStatus status) {
        Payment payment = new Payment();
        payment.setOrder(order);
        payment.setProvider(PaymentProvider.STRIPE);
        payment.setProviderPaymentId(providerPaymentId);
        payment.setStatus(status);
        payment.setAmount(order.getTotal());
        payment.setCurrency("EUR");
        return payment;
    }
}
