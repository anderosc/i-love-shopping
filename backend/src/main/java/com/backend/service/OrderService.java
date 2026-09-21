package com.backend.service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Comparator;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import java.util.regex.Pattern;

import org.springframework.http.HttpStatus;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.backend.dto.CheckoutAddressRequest;
import com.backend.dto.CheckoutRequest;
import com.backend.dto.MailBody;
import com.backend.dto.OrderDetailsResponse;
import com.backend.dto.OrderItemResponse;
import com.backend.dto.OrderResponse;
import com.backend.dto.OrderStatusHistoryResponse;
import com.backend.dto.OrderSummaryResponse;
import com.backend.dto.RefundResponse;
import com.backend.dto.ShipmentResponse;
import com.backend.entity.Address;
import com.backend.entity.Cart;
import com.backend.entity.CartItem;
import com.backend.entity.DeliveryOption;
import com.backend.entity.Order;
import com.backend.entity.OrderItem;
import com.backend.entity.OrderStatus;
import com.backend.entity.Payment;
import com.backend.entity.PaymentProvider;
import com.backend.entity.Product;
import com.backend.entity.Refund;
import com.backend.entity.Shipment;
import com.backend.entity.User;
import com.backend.repository.AddressRepository;
import com.backend.repository.CartItemRepository;
import com.backend.repository.CartRepository;
import com.backend.repository.DeliveryOptionRepository;
import com.backend.repository.OrderItemRepository;
import com.backend.repository.OrderRepository;
import com.backend.repository.ProductRepository;
import com.backend.repository.PaymentRepository;
import com.backend.repository.OrderStatusHistoryRepository;
import com.backend.repository.RefundRepository;
import com.backend.repository.ShipmentRepository;
import com.backend.entity.OrderStatusHistory;
import com.backend.service.cart.CartService;

@Service
public class OrderService {
    private static final String DEFAULT_CURRENCY = "EUR";
    private static final Pattern POSTAL_CODE_PATTERN = Pattern.compile("^[A-Za-z0-9][A-Za-z0-9 -]{1,11}$");
    private static final Pattern PHONE_NUMBER_PATTERN = Pattern.compile("^\\+[1-9]\\d{7,14}$");

    private final CartRepository cartRepository;
    private final CartItemRepository cartItemRepository;
    private final ProductRepository productRepository;
    private final AddressRepository addressRepository;
    private final DeliveryOptionRepository deliveryOptionRepository;
    private final OrderRepository orderRepository;
    private final OrderItemRepository orderItemRepository;
    private final CountryPhoneService countryPhoneService;
    private final PaymentService paymentService;
    private final PaymentRepository paymentRepository;
    private final OrderStatusHistoryRepository orderStatusHistoryRepository;
    private final ShipmentRepository shipmentRepository;
    private final RefundRepository refundRepository;
    private final ApplicationEventPublisher eventPublisher;
    private final CartService cartService;

    public OrderService(
            CartRepository cartRepository,
            CartItemRepository cartItemRepository,
            ProductRepository productRepository,
            AddressRepository addressRepository,
            DeliveryOptionRepository deliveryOptionRepository,
            OrderRepository orderRepository,
            OrderItemRepository orderItemRepository,
            CountryPhoneService countryPhoneService,
            PaymentService paymentService,
            PaymentRepository paymentRepository,
            OrderStatusHistoryRepository orderStatusHistoryRepository,
            ShipmentRepository shipmentRepository,
            RefundRepository refundRepository,
            ApplicationEventPublisher eventPublisher,
            CartService cartService) {
        this.cartRepository = cartRepository;
        this.cartItemRepository = cartItemRepository;
        this.productRepository = productRepository;
        this.addressRepository = addressRepository;
        this.deliveryOptionRepository = deliveryOptionRepository;
        this.orderRepository = orderRepository;
        this.orderItemRepository = orderItemRepository;
        this.countryPhoneService = countryPhoneService;
        this.paymentService = paymentService;
        this.paymentRepository = paymentRepository;
        this.orderStatusHistoryRepository = orderStatusHistoryRepository;
        this.shipmentRepository = shipmentRepository;
        this.refundRepository = refundRepository;
        this.eventPublisher = eventPublisher;
        this.cartService = cartService;
    }

    @Transactional
    public OrderResponse checkout(User user, String guestToken, CheckoutRequest request) {
        Cart cart = resolveCart(user, guestToken);
        List<CartItem> cartItems = cartItemRepository.findByCartIdOrderByCreatedAtAsc(cart.getId());
        if (cartItems.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Your cart is empty.");
        }

        if (request.contactEmail() == null || request.contactEmail().isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Contact email is required.");
        }

        for (CartItem cartItem : cartItems) {
            Product product = cartItem.getProduct();
            if (cartItem.getQuantity() > product.getStockQuantity()) {
                throw new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "\"" + product.getName() + "\" only has " + product.getStockQuantity() + " unit(s) left.");
            }
        }

        BigDecimal total = cartItems.stream()
                .map(item -> item.getProduct().getPrice().multiply(BigDecimal.valueOf(item.getQuantity())))
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        Order order = new Order();
        order.setUser(user);
        order.setCurrency(DEFAULT_CURRENCY);
        order.setContactEmail(request.contactEmail().trim());
        order.setContactPhone(normalizeRequiredPhone(request.contactPhone()));
        applyShippingAddress(order, user, request);
        DeliveryOption deliveryOption = applyDeliveryOption(order, request.shippingMethodId());
        BigDecimal shippingCost = deliveryOption.getPrice().setScale(2, RoundingMode.HALF_UP);
        BigDecimal orderTotal = total.add(shippingCost).setScale(2, RoundingMode.HALF_UP);
        PaymentService.PaymentResult paymentResult = applyPayment(order, request, orderTotal, user, guestToken);
        order.setSubtotal(total.setScale(2, RoundingMode.HALF_UP));
        order.setShippingCost(shippingCost);
        order.setTotal(orderTotal);

        order = orderRepository.save(order);
        recordStatus(order, null, OrderStatus.PENDING_PAYMENT, "Payment initiated.");

        Payment payment = new Payment();
        payment.setOrder(order);
        payment.setProvider(PaymentProvider.STRIPE);
        payment.setProviderPaymentId(paymentResult.paymentIntentId());
        payment.setStatus(paymentResult.status());
        payment.setAmount(orderTotal);
        payment.setCurrency(DEFAULT_CURRENCY);
        payment.setFailureCode(paymentResult.failureCode());
        payment.setFailureMessage(paymentResult.failureMessage());
        paymentRepository.save(payment);

        for (CartItem cartItem : cartItems) {
            Product product = cartItem.getProduct();

            OrderItem orderItem = new OrderItem();
            orderItem.setOrder(order);
            orderItem.setProduct(product);
            orderItem.setProductName(product.getName());
            orderItem.setSku(product.getSku());
            orderItem.setUnitPrice(product.getPrice());
            orderItem.setQuantity(cartItem.getQuantity());
            BigDecimal lineTotal = product.getPrice().multiply(BigDecimal.valueOf(cartItem.getQuantity()));
            orderItem.setLineTotal(lineTotal);
            orderItemRepository.save(orderItem);

        }

        if (paymentResult.status() == com.backend.entity.PaymentStatus.SUCCESSFUL) {
            finalizeSuccessfulPayment(order, payment, cartItems, user, guestToken);
        } else if (paymentResult.status() == com.backend.entity.PaymentStatus.FAILED) {
            transitionStatus(order, OrderStatus.PAYMENT_FAILED, paymentFailureNote(payment));
            payment.setProcessedAt(LocalDateTime.now());
            orderRepository.save(order);
            paymentRepository.save(payment);
            eventPublisher.publishEvent(new OrderConfirmationEmailRequested(MailBody.paymentFailed(order)));
        } else {
            eventPublisher.publishEvent(new PaymentStatusRequested(order.getId(), paymentResult.status()));
        }

        return toResponse(order);
    }

    @Transactional(readOnly = true)
    public OrderResponse findByIdForUser(User user, Long orderId) {
        Order order = orderRepository.findByIdAndUserId(orderId, user.getId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Order not found."));
        return toResponse(order);
    }

    @Transactional(readOnly = true)
    public List<OrderSummaryResponse> findOrdersForUser(User user, OrderStatus status, LocalDate fromDate, LocalDate toDate) {
        return findOrdersForUser(user, status, fromDate, toDate, "date", "desc");
        }

        @Transactional(readOnly = true)
        public List<OrderSummaryResponse> findOrdersForUser(
            User user,
            OrderStatus status,
            LocalDate fromDate,
            LocalDate toDate,
            String sortBy,
            String sortDirection) {
        validateDateRange(fromDate, toDate);
        LocalDateTime fromDateTime = fromDate == null ? null : fromDate.atStartOfDay();
        LocalDateTime toDateTimeExclusive = toDate == null ? null : toDate.plusDays(1).atStartOfDay();
        Comparator<Order> comparator = buildOrderComparator(sortBy, sortDirection);

        return orderRepository.findByUserId(user.getId())
                .stream()
                .filter(order -> status == null || order.getStatus() == status)
                .filter(order -> fromDateTime == null || !order.getCreatedAt().isBefore(fromDateTime))
                .filter(order -> toDateTimeExclusive == null || order.getCreatedAt().isBefore(toDateTimeExclusive))
            .sorted(comparator)
                .map(this::toSummaryResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public OrderDetailsResponse findDetailsByIdForUser(User user, Long orderId) {
        Order order = orderRepository.findByIdAndUserId(orderId, user.getId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Order not found."));
        return toDetailsResponse(order);
    }

    @Transactional
    public OrderDetailsResponse cancelOrderForUser(User user, Long orderId, String reason) {
        Order order = orderRepository.findByIdAndUserId(orderId, user.getId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Order not found."));
        List<Shipment> shipments = shipmentRepository.findByOrderIdOrderByCreatedAtAsc(orderId);
        if (!canCancel(order, shipments)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "This order can no longer be canceled.");
        }

        String note = isBlank(reason) ? "Order canceled by customer." : "Order canceled by customer: " + reason.trim();
        order.setCancelledAt(LocalDateTime.now());

        if (order.getStatus() == OrderStatus.PAYMENT_SUCCESSFUL) {
            Payment payment = paymentRepository.findTopByOrderIdOrderByCreatedAtDesc(order.getId())
                    .orElseThrow(() -> new ResponseStatusException(
                            HttpStatus.CONFLICT,
                            "The payment record could not be found for this order."));

            Refund refund = new Refund();
            refund.setOrder(order);
            refund.setPayment(payment);
            refund.setAmount(order.getTotal());
            refund.setReason(reason == null ? null : reason.trim());
            refund.setCreatedBy(user);
            refundRepository.saveAndFlush(refund);

            transitionStatus(order, OrderStatus.REFUND_PENDING, note + " Refund requested.");
            orderRepository.saveAndFlush(order);
            eventPublisher.publishEvent(new RefundRequested(order.getId(), refund.getId()));
        } else {
            transitionStatus(order, OrderStatus.CANCELED, note);
            orderRepository.save(order);
            eventPublisher.publishEvent(new OrderConfirmationEmailRequested(com.backend.dto.MailBody.orderCancelled(order)));
        }

        return findDetailsByIdForUser(user, orderId);
    }

    private void applyShippingAddress(Order order, User user, CheckoutRequest request) {
        if (request.addressId() != null) {
            if (user == null) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Guests must enter a shipping address.");
            }
            Address address = addressRepository.findByIdAndUserId(request.addressId(), user.getId())
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, "Address not found."));
            order.setShippingFirstName(address.getFirstName());
            order.setShippingLastName(address.getLastName());
            order.setShippingCompanyName(normalizeOptionalText(address.getCompanyName()));
            order.setShippingAddressLine1(address.getAddressLine1().trim());
            order.setShippingAddressLine2(normalizeOptionalText(address.getAddressLine2()));
            order.setShippingCity(address.getCity().trim());
            order.setShippingState(normalizeOptionalText(address.getState()));
            order.setShippingPostalCode(address.getPostalCode().trim());
            order.setShippingCountryCode(address.getCountryCode().trim().toUpperCase(Locale.ROOT));
            validateShippingDetails(address.getPostalCode(), address.getCountryCode());
            order.setShippingPhone(normalizeOptionalPhone(address.getPhone(), "Shipping phone"));
            return;
        }

        CheckoutAddressRequest shipping = request.shippingAddress();
        if (shipping == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "A shipping address is required.");
        }
        if (isBlank(shipping.firstName()) || isBlank(shipping.lastName())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "First and last name are required.");
        }
        if (isBlank(shipping.addressLine1())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Address line 1 is required.");
        }
        if (isBlank(shipping.city())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "City is required.");
        }
        validateShippingDetails(shipping.postalCode(), shipping.countryCode());

        order.setShippingFirstName(shipping.firstName().trim());
        order.setShippingLastName(shipping.lastName().trim());
        order.setShippingCompanyName(normalizeOptionalText(shipping.companyName()));
        order.setShippingAddressLine1(shipping.addressLine1().trim());
        order.setShippingAddressLine2(normalizeOptionalText(shipping.addressLine2()));
        order.setShippingCity(shipping.city().trim());
        order.setShippingState(normalizeOptionalText(shipping.state()));
        order.setShippingPostalCode(shipping.postalCode().trim());
        order.setShippingCountryCode(shipping.countryCode().trim().toUpperCase(Locale.ROOT));
        order.setShippingPhone(normalizeOptionalPhone(shipping.phone(), "Shipping phone"));
    }

    private DeliveryOption applyDeliveryOption(Order order, UUID shippingMethodId) {
        if (shippingMethodId == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "A delivery option must be selected.");
        }
        DeliveryOption deliveryOption = deliveryOptionRepository.findById(shippingMethodId)
                .filter(DeliveryOption::isActive)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, "Delivery option not found."));
        order.setShippingMethodId(deliveryOption.getId());
        order.setEstimatedDeliveryFrom(LocalDate.now().plusDays(deliveryOption.getEstimatedDaysMin()));
        order.setEstimatedDeliveryTo(LocalDate.now().plusDays(deliveryOption.getEstimatedDaysMax()));
        return deliveryOption;
    }

    private PaymentService.PaymentResult applyPayment(Order order, CheckoutRequest request, BigDecimal total, User user, String guestToken) {
        String paymentMethod = request.paymentMethod() == null ? "" : request.paymentMethod().trim().toLowerCase();
        if (!"card".equals(paymentMethod)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Stripe card payment is required.");
        }
        order.setPaymentMethod(paymentMethod);

        PaymentService.PaymentResult paymentResult = paymentService.getPaymentResult(request.paymentIntentId(), total, user, guestToken);
        order.setPaymentReference(paymentResult.paymentIntentId());
        order.setStatus(OrderStatus.PENDING_PAYMENT);
        return paymentResult;
    }

    private void finalizeSuccessfulPayment(
            Order order,
            Payment payment,
            List<CartItem> cartItems,
            User user,
            String guestToken) {
        List<Long> productIds = cartItems.stream().map(item -> item.getProduct().getId()).toList();
        List<Product> lockedProducts = productRepository.findAllByIdInOrderByIdAscForUpdate(productIds);
        if (lockedProducts.size() != productIds.size()) {
            transitionStatus(order, OrderStatus.PAYMENT_FAILED, "Payment failed because one or more products are unavailable.");
            payment.setStatus(com.backend.entity.PaymentStatus.FAILED);
            payment.setFailureCode("product_unavailable");
            payment.setFailureMessage("One or more products could not be locked for inventory processing.");
            payment.setProcessedAt(LocalDateTime.now());
            orderRepository.save(order);
            paymentRepository.save(payment);
            eventPublisher.publishEvent(new OrderConfirmationEmailRequested(MailBody.paymentFailed(order)));
            return;
        }

        java.util.Map<Long, Product> productById = lockedProducts.stream()
                .collect(java.util.stream.Collectors.toMap(Product::getId, product -> product));

        for (CartItem item : cartItems) {
            Product product = productById.get(item.getProduct().getId());
            if (product == null || product.getStockQuantity() < item.getQuantity()) {
                transitionStatus(order, OrderStatus.PAYMENT_FAILED, "Payment failed because inventory is unavailable.");
                payment.setStatus(com.backend.entity.PaymentStatus.FAILED);
                payment.setFailureCode("inventory_unavailable");
                payment.setFailureMessage("One or more order items are no longer in stock.");
                payment.setProcessedAt(LocalDateTime.now());
                orderRepository.save(order);
                paymentRepository.save(payment);
                eventPublisher.publishEvent(new OrderConfirmationEmailRequested(MailBody.paymentFailed(order)));
                return;
            }
        }

        for (CartItem item : cartItems) {
            Product product = productById.get(item.getProduct().getId());
            product.setStockQuantity(product.getStockQuantity() - item.getQuantity());
            productRepository.save(product);
        }

        transitionStatus(order, OrderStatus.PAYMENT_SUCCESSFUL, "Payment processed successfully.");
        order.setPlacedAt(LocalDateTime.now());
        payment.setProcessedAt(LocalDateTime.now());
        orderRepository.save(order);
        paymentRepository.save(payment);
        cartService.clear(user, guestToken);
        List<OrderItem> orderItems = orderItemRepository.findByOrderIdOrderByIdAsc(order.getId());
        eventPublisher.publishEvent(new OrderConfirmationEmailRequested(
                MailBody.orderConfirmation(order, orderItems)));
    }

    private String paymentFailureNote(Payment payment) {
        return payment.getFailureMessage() == null || payment.getFailureMessage().isBlank()
                ? "Payment processing failed."
                : payment.getFailureMessage();
    }

    private Cart resolveCart(User user, String guestToken) {
        if (user != null) {
            return cartRepository.findByUserId(user.getId())
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, "Your cart is empty."));
        }
        if (guestToken == null || guestToken.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Your cart is empty.");
        }
        String hashedToken = hashGuestToken(guestToken);
        return cartRepository.findByGuestTokenHash(hashedToken)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, "Your cart is empty."));
    }

    private String hashGuestToken(String rawToken) {
        try {
            byte[] digest = java.security.MessageDigest.getInstance("SHA-256")
                    .digest(rawToken.getBytes(java.nio.charset.StandardCharsets.UTF_8));
            return java.util.Base64.getUrlEncoder().withoutPadding().encodeToString(digest);
        } catch (java.security.NoSuchAlgorithmException exception) {
            throw new IllegalStateException("SHA-256 is not available.", exception);
        }
    }

    private boolean isBlank(String value) {
        return value == null || value.isBlank();
    }

    private void validateShippingDetails(String postalCode, String countryCode) {
        if (isBlank(postalCode) || !POSTAL_CODE_PATTERN.matcher(postalCode.trim()).matches()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Enter a valid postal code.");
        }
        if (isBlank(countryCode) || !countryPhoneService.isSupportedCountry(countryCode)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Select a valid country.");
        }
    }

    private String normalizeOptionalPhone(String phone, String fieldName) {
        if (isBlank(phone)) {
            return null;
        }
        String normalizedPhone = phone.replaceAll("[\\s().-]", "");
        if (!PHONE_NUMBER_PATTERN.matcher(normalizedPhone).matches()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    fieldName + " must be a valid international phone number.");
        }
        return normalizedPhone;
    }

    private String normalizeRequiredPhone(String phone) {
        if (isBlank(phone)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Contact phone is required.");
        }
        return normalizeOptionalPhone(phone, "Contact phone");
    }

    private String normalizeOptionalText(String value) {
        if (value == null) {
            return null;
        }
        String trimmedValue = value.trim();
        return trimmedValue.isEmpty() ? null : trimmedValue;
    }

    private OrderResponse toResponse(Order order) {
        List<OrderItemResponse> items = orderItemRepository.findByOrderIdOrderByIdAsc(order.getId()).stream()
                .map(OrderItemResponse::from)
                .toList();
        Payment payment = paymentRepository.findTopByOrderIdOrderByCreatedAtDesc(order.getId()).orElse(null);
        return OrderResponse.from(order, items, payment);
    }

    private OrderSummaryResponse toSummaryResponse(Order order) {
        List<OrderItemResponse> items = orderItemRepository.findByOrderIdOrderByIdAsc(order.getId()).stream()
                .map(OrderItemResponse::from)
                .toList();
        List<Shipment> shipments = shipmentRepository.findByOrderIdOrderByCreatedAtAsc(order.getId());
        List<Refund> refunds = refundRepository.findByOrderIdOrderByCreatedAtDesc(order.getId());
        Shipment latestShipment = shipments.isEmpty() ? null : shipments.get(shipments.size() - 1);
        Refund latestRefund = refunds.isEmpty() ? null : refunds.get(0);

        return new OrderSummaryResponse(
                order.getId(),
                order.getOrderNumber(),
                order.getStatus().name(),
                order.getCurrency(),
                order.getTotal(),
                items.stream().mapToInt(OrderItemResponse::quantity).sum(),
                latestShipment == null ? null : latestShipment.getStatus().name(),
                latestShipment == null ? null : latestShipment.getTrackingNumber(),
                latestRefund == null ? null : latestRefund.getStatus().name(),
                canCancel(order, shipments),
                order.getCreatedAt());
    }

    private OrderDetailsResponse toDetailsResponse(Order order) {
        List<OrderItemResponse> items = orderItemRepository.findByOrderIdOrderByIdAsc(order.getId()).stream()
                .map(OrderItemResponse::from)
                .toList();
        List<Shipment> shipments = shipmentRepository.findByOrderIdOrderByCreatedAtAsc(order.getId());
        List<RefundResponse> refunds = refundRepository.findByOrderIdOrderByCreatedAtDesc(order.getId()).stream()
                .map(RefundResponse::from)
                .toList();
        Payment payment = paymentRepository.findTopByOrderIdOrderByCreatedAtDesc(order.getId()).orElse(null);
        return OrderDetailsResponse.from(
                order,
                canCancel(order, shipments),
                items,
                orderStatusHistoryRepository.findByOrderIdOrderByCreatedAtAsc(order.getId()).stream()
                        .map(OrderStatusHistoryResponse::from)
                        .toList(),
                shipments.stream().map(ShipmentResponse::from).toList(),
            refunds,
            payment == null ? null : payment.getFailureCode(),
            payment == null ? null : payment.getFailureMessage());
    }

        private Comparator<Order> buildOrderComparator(String sortBy, String sortDirection) {
        boolean ascending = "asc".equalsIgnoreCase(sortDirection);
        Comparator<Order> comparator;
        if ("status".equalsIgnoreCase(sortBy)) {
            comparator = Comparator.comparingInt((Order order) -> order.getStatus().ordinal())
                .thenComparing(Order::getCreatedAt)
                .thenComparing(Order::getId);
        } else {
            comparator = Comparator.comparing(Order::getCreatedAt)
                .thenComparing(Order::getId);
        }

        return ascending ? comparator : comparator.reversed();
        }

    private void recordStatus(Order order, OrderStatus oldStatus, OrderStatus newStatus, String note) {
        OrderStatusHistory history = new OrderStatusHistory();
        history.setOrder(order);
        history.setOldStatus(oldStatus);
        history.setNewStatus(newStatus);
        history.setNote(note);
        orderStatusHistoryRepository.save(history);
    }

    private void transitionStatus(Order order, OrderStatus newStatus, String note) {
        OrderStatus oldStatus = order.getStatus();
        order.setStatus(newStatus);
        recordStatus(order, oldStatus, newStatus, note);
    }

    private boolean canCancel(Order order, List<Shipment> shipments) {
        if (order.getStatus() == OrderStatus.CANCELED
                || order.getStatus() == OrderStatus.REFUND_PENDING
                || order.getStatus() == OrderStatus.REFUNDED) {
            return false;
        }

        return shipments.stream().allMatch(shipment -> shipment.getStatus() == com.backend.entity.ShipmentStatus.PENDING);
    }

    private void validateDateRange(LocalDate fromDate, LocalDate toDate) {
        if (fromDate != null && toDate != null && fromDate.isAfter(toDate)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "The start date must be on or before the end date.");
        }
    }
}
