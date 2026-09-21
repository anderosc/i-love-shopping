package com.backend.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicReference;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.web.server.ResponseStatusException;

import com.backend.dto.CheckoutAddressRequest;
import com.backend.dto.CheckoutRequest;
import com.backend.dto.OrderDetailsResponse;
import com.backend.dto.OrderResponse;
import com.backend.dto.OrderSummaryResponse;
import com.backend.entity.Address;
import com.backend.entity.Cart;
import com.backend.entity.CartItem;
import com.backend.entity.DeliveryOption;
import com.backend.entity.Order;
import com.backend.entity.OrderStatus;
import com.backend.entity.OrderItem;
import com.backend.entity.Payment;
import com.backend.entity.PaymentProvider;
import com.backend.entity.PaymentStatus;
import com.backend.entity.Product;
import com.backend.entity.User;
import com.backend.repository.AddressRepository;
import com.backend.repository.CartItemRepository;
import com.backend.repository.CartRepository;
import com.backend.repository.DeliveryOptionRepository;
import com.backend.repository.OrderItemRepository;
import com.backend.repository.OrderRepository;
import com.backend.repository.OrderStatusHistoryRepository;
import com.backend.repository.PaymentRepository;
import com.backend.repository.ProductRepository;
import com.backend.repository.RefundRepository;
import com.backend.repository.ShipmentRepository;
import com.backend.service.cart.CartService;

class OrderServiceTest {
    private CartRepository cartRepository;
    private CartItemRepository cartItemRepository;
    private ProductRepository productRepository;
    private AddressRepository addressRepository;
    private DeliveryOptionRepository deliveryOptionRepository;
    private OrderRepository orderRepository;
    private OrderItemRepository orderItemRepository;
    private CountryPhoneService countryPhoneService;
    private PaymentService paymentService;
    private PaymentRepository paymentRepository;
    private OrderStatusHistoryRepository orderStatusHistoryRepository;
    private ShipmentRepository shipmentRepository;
    private RefundRepository refundRepository;
    private ApplicationEventPublisher eventPublisher;
    private CartService cartService;
    private OrderService orderService;

    @BeforeEach
    void setUp() {
        cartRepository = mock(CartRepository.class);
        cartItemRepository = mock(CartItemRepository.class);
        productRepository = mock(ProductRepository.class);
        addressRepository = mock(AddressRepository.class);
        deliveryOptionRepository = mock(DeliveryOptionRepository.class);
        orderRepository = mock(OrderRepository.class);
        orderItemRepository = mock(OrderItemRepository.class);
        countryPhoneService = mock(CountryPhoneService.class);
        paymentService = mock(PaymentService.class);
        paymentRepository = mock(PaymentRepository.class);
        orderStatusHistoryRepository = mock(OrderStatusHistoryRepository.class);
        shipmentRepository = mock(ShipmentRepository.class);
        refundRepository = mock(RefundRepository.class);
        eventPublisher = mock(ApplicationEventPublisher.class);
        cartService = mock(CartService.class);
        orderService = new OrderService(
                cartRepository,
                cartItemRepository,
                productRepository,
                addressRepository,
                deliveryOptionRepository,
                orderRepository,
                orderItemRepository,
                countryPhoneService,
                paymentService,
                paymentRepository,
                orderStatusHistoryRepository,
                shipmentRepository,
                refundRepository,
                eventPublisher,
                cartService);
    }

    @Test
    void checkoutCalculatesTotalsAndCompletesSuccessfulPayment() {
        User user = user(1L, "shopper@example.com");
        Cart cart = cart(5L, user);
        Product productOne = product(11L, "Notebook", "notebook", new BigDecimal("4.99"), 10);
        Product productTwo = product(12L, "Pen", "pen", new BigDecimal("3.50"), 10);
        DeliveryOption deliveryOption = deliveryOption("Standard delivery", new BigDecimal("4.50"), 2, 4);
        List<OrderItem> savedItems = new ArrayList<>();
        AtomicReference<Order> savedOrder = new AtomicReference<>();
        AtomicReference<Payment> savedPayment = new AtomicReference<>();

        when(cartRepository.findByUserId(1L)).thenReturn(Optional.of(cart));
        when(cartItemRepository.findByCartIdOrderByCreatedAtAsc(5L)).thenReturn(List.of(
                cartItem(cart, productOne, 2),
                cartItem(cart, productTwo, 3)));
        when(countryPhoneService.isSupportedCountry("US")).thenReturn(true);
            when(deliveryOptionRepository.findById(deliveryOption.getId())).thenReturn(Optional.of(deliveryOption));
            when(paymentService.getPaymentResult("pi_123", new BigDecimal("24.98"), user, null))
                .thenReturn(PaymentService.PaymentResult.success("pi_123"));
        when(productRepository.findAllByIdInOrderByIdAscForUpdate(List.of(11L, 12L))).thenReturn(List.of(productOne, productTwo));
        when(orderRepository.save(any(Order.class))).thenAnswer(invocation -> {
            Order order = invocation.getArgument(0);
            order.setId(42L);
            order.setOrderNumber("ORD-TEST-1");
            order.setCreatedAt(LocalDateTime.of(2026, 1, 15, 10, 0));
            order.setUpdatedAt(order.getCreatedAt());
            savedOrder.set(order);
            return order;
        });
        when(orderItemRepository.save(any(OrderItem.class))).thenAnswer(invocation -> {
            OrderItem item = invocation.getArgument(0);
            item.setId((long) savedItems.size() + 1);
            savedItems.add(item);
            return item;
        });
        when(orderItemRepository.findByOrderIdOrderByIdAsc(42L)).thenAnswer(invocation -> savedItems);
        when(paymentRepository.save(any(Payment.class))).thenAnswer(invocation -> {
            Payment payment = invocation.getArgument(0);
            payment.setId(77L);
            payment.setCreatedAt(LocalDateTime.now());
            savedPayment.set(payment);
            return payment;
        });
        when(paymentRepository.findTopByOrderIdOrderByCreatedAtDesc(42L)).thenAnswer(invocation -> Optional.ofNullable(savedPayment.get()));
        when(orderStatusHistoryRepository.findByOrderIdOrderByCreatedAtAsc(42L)).thenReturn(List.of());
        when(shipmentRepository.findByOrderIdOrderByCreatedAtAsc(42L)).thenReturn(List.of());
        when(refundRepository.findByOrderIdOrderByCreatedAtDesc(42L)).thenReturn(List.of());
        when(productRepository.save(any(Product.class))).thenAnswer(invocation -> invocation.getArgument(0));

        CheckoutRequest request = new CheckoutRequest(
                "shopper@example.com",
                "+14155550123",
                null,
                new CheckoutAddressRequest(
                        "Jane",
                        "Doe",
                        null,
                        "123 Main St",
                        null,
                        "New York",
                        null,
                        "10001",
                        "US",
                        null),
                        deliveryOption.getId(),
                "card",
                "pi_123");

                    OrderResponse response = orderService.checkout(user, null, request);

        assertEquals(42L, response.id());
        assertEquals("PAYMENT_SUCCESSFUL", response.status());
                    assertEquals(new BigDecimal("24.98"), response.total());
        assertEquals("pi_123", response.paymentReference());
        assertEquals(2, response.items().size());
        assertEquals(null, response.paymentFailureCode());
        assertEquals(null, response.paymentFailureMessage());
        assertNotNull(savedOrder.get());
                    assertEquals(new BigDecimal("24.98"), savedOrder.get().getTotal());
        assertEquals(new BigDecimal("20.48"), savedOrder.get().getSubtotal());
                    assertEquals(new BigDecimal("4.50"), savedOrder.get().getShippingCost());
        assertEquals(PaymentStatus.SUCCESSFUL, savedPayment.get().getStatus());
        assertNotNull(savedOrder.get().getPlacedAt());
        assertEquals(8, productOne.getStockQuantity());
        assertEquals(7, productTwo.getStockQuantity());
        verify(cartService).clear(user, null);
    }

    @Test
    void sortsOrdersByStatusAndDate() {
        User user = user(1L, "shopper@example.com");
        Order pending = order(1L, OrderStatus.PENDING_PAYMENT, "ORD-1", LocalDateTime.of(2026, 1, 3, 10, 0), new BigDecimal("10.00"));
        Order failed = order(2L, OrderStatus.PAYMENT_FAILED, "ORD-2", LocalDateTime.of(2026, 1, 1, 10, 0), new BigDecimal("20.00"));
        Order canceled = order(3L, OrderStatus.CANCELED, "ORD-3", LocalDateTime.of(2026, 1, 2, 10, 0), new BigDecimal("30.00"));
        when(orderRepository.findByUserId(1L)).thenReturn(List.of(canceled, pending, failed));
        when(orderItemRepository.findByOrderIdOrderByIdAsc(anyLong())).thenReturn(List.of());
        when(shipmentRepository.findByOrderIdOrderByCreatedAtAsc(anyLong())).thenReturn(List.of());
        when(refundRepository.findByOrderIdOrderByCreatedAtDesc(anyLong())).thenReturn(List.of());

        List<OrderSummaryResponse> byStatus = orderService.findOrdersForUser(user, null, null, null, "status", "asc");
        assertEquals(List.of(1L, 2L, 3L), byStatus.stream().map(OrderSummaryResponse::id).toList());

        List<OrderSummaryResponse> byDate = orderService.findOrdersForUser(
                user,
                null,
                LocalDate.of(2026, 1, 1),
                LocalDate.of(2026, 1, 2),
                "date",
                "desc");
        assertEquals(List.of(3L, 2L), byDate.stream().map(OrderSummaryResponse::id).toList());
    }

    @Test
    void cancelsUnprocessedOrders() {
        User user = user(1L, "shopper@example.com");
        Order order = order(5L, OrderStatus.PENDING_PAYMENT, "ORD-5", LocalDateTime.of(2026, 1, 1, 10, 0), new BigDecimal("15.00"));
        order.setUser(user);
        order.setContactEmail("shopper@example.com");
        order.setShippingFirstName("Jane");
        order.setShippingLastName("Doe");
        order.setShippingAddressLine1("123 Main St");
        order.setShippingCity("New York");
        order.setShippingPostalCode("10001");
        order.setShippingCountryCode("US");
        order.setPaymentMethod("card");

        when(orderRepository.findByIdAndUserId(5L, 1L)).thenReturn(Optional.of(order));
        when(orderRepository.save(any(Order.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(orderItemRepository.findByOrderIdOrderByIdAsc(5L)).thenReturn(List.of());
        when(shipmentRepository.findByOrderIdOrderByCreatedAtAsc(5L)).thenReturn(List.of());
        when(refundRepository.findByOrderIdOrderByCreatedAtDesc(5L)).thenReturn(List.of());
        when(orderStatusHistoryRepository.findByOrderIdOrderByCreatedAtAsc(5L)).thenReturn(List.of());
        when(paymentRepository.findTopByOrderIdOrderByCreatedAtDesc(5L)).thenReturn(Optional.empty());

        OrderDetailsResponse response = orderService.cancelOrderForUser(user, 5L, null);

        assertEquals("CANCELED", response.status());
        assertEquals(false, response.canCancel());
        assertNotNull(order.getCancelledAt());
        verify(orderRepository, atLeastOnce()).save(any(Order.class));
        verify(orderStatusHistoryRepository, atLeastOnce()).save(any());
        verify(eventPublisher, atLeastOnce()).publishEvent(any(OrderConfirmationEmailRequested.class));
    }

    @Test
    void rejectsCheckoutWithInvalidShippingAddress() {
        User user = user(1L, "shopper@example.com");
        Cart cart = cart(5L, user);
        Product product = product(11L, "Notebook", "notebook", new BigDecimal("4.99"), 10);

        when(cartRepository.findByUserId(1L)).thenReturn(Optional.of(cart));
        when(cartItemRepository.findByCartIdOrderByCreatedAtAsc(5L)).thenReturn(List.of(cartItem(cart, product, 1)));

        CheckoutRequest request = new CheckoutRequest(
                "shopper@example.com",
                "+14155550123",
                null,
                new CheckoutAddressRequest(
                        "Jane",
                        "Doe",
                        null,
                        "123 Main St",
                        null,
                        "New York",
                        null,
                        "!",
                        "US",
                        null),
                java.util.UUID.randomUUID(),
                "card",
                "pi_123");

        when(countryPhoneService.isSupportedCountry("US")).thenReturn(true);

        ResponseStatusException exception = assertThrows(ResponseStatusException.class,
                () -> orderService.checkout(user, null, request));

        assertEquals(400, exception.getStatusCode().value());
        assertEquals("Enter a valid postal code.", exception.getReason());
    }

    private User user(Long id, String email) {
        User user = new User();
        user.setId(id);
        user.setEmail(email);
        return user;
    }

    private Cart cart(Long id, User user) {
        Cart cart = new Cart();
        cart.setId(id);
        cart.setUser(user);
        cart.setCurrency("EUR");
        return cart;
    }

    private DeliveryOption deliveryOption(String name, BigDecimal price, int minDays, int maxDays) {
        DeliveryOption option = new DeliveryOption();
        option.setId(java.util.UUID.randomUUID());
        option.setName(name);
        option.setPrice(price);
        option.setEstimatedDaysMin(minDays);
        option.setEstimatedDaysMax(maxDays);
        option.setActive(true);
        return option;
    }

    private Product product(Long id, String name, String slug, BigDecimal price, int stockQuantity) {
        Product product = new Product();
        product.setId(id);
        product.setName(name);
        product.setSlug(slug);
        product.setPrice(price);
        product.setStockQuantity(stockQuantity);
        return product;
    }

    private CartItem cartItem(Cart cart, Product product, int quantity) {
        CartItem item = new CartItem();
        item.setCart(cart);
        item.setProduct(product);
        item.setQuantity(quantity);
        return item;
    }

    private Order order(Long id, OrderStatus status, String orderNumber, LocalDateTime createdAt, BigDecimal total) {
        Order order = new Order();
        order.setId(id);
        order.setStatus(status);
        order.setOrderNumber(orderNumber);
        order.setCreatedAt(createdAt);
        order.setUpdatedAt(createdAt);
        order.setCurrency("EUR");
        order.setTotal(total);
        order.setSubtotal(total);
        return order;
    }
}
