package com.backend.service;

import java.math.BigDecimal;
import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;

import org.springframework.http.HttpStatus;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.backend.dto.CheckoutAddressRequest;
import com.backend.dto.CheckoutRequest;
import com.backend.dto.MailBody;
import com.backend.dto.OrderItemResponse;
import com.backend.dto.OrderResponse;
import com.backend.entity.Address;
import com.backend.entity.Cart;
import com.backend.entity.CartItem;
import com.backend.entity.Order;
import com.backend.entity.OrderItem;
import com.backend.entity.OrderStatus;
import com.backend.entity.Payment;
import com.backend.entity.PaymentProvider;
import com.backend.entity.Product;
import com.backend.entity.User;
import com.backend.repository.AddressRepository;
import com.backend.repository.CartItemRepository;
import com.backend.repository.CartRepository;
import com.backend.repository.OrderItemRepository;
import com.backend.repository.OrderRepository;
import com.backend.repository.ProductRepository;
import com.backend.repository.PaymentRepository;
import com.backend.repository.OrderStatusHistoryRepository;
import com.backend.entity.OrderStatusHistory;

@Service
public class OrderService {
    private static final String DEFAULT_CURRENCY = "EUR";
    private static final Pattern POSTAL_CODE_PATTERN = Pattern.compile("^[A-Za-z0-9][A-Za-z0-9 -]{1,11}$");
    private static final Pattern PHONE_NUMBER_PATTERN = Pattern.compile("^\\+[1-9]\\d{7,14}$");

    private final CartRepository cartRepository;
    private final CartItemRepository cartItemRepository;
    private final ProductRepository productRepository;
    private final AddressRepository addressRepository;
    private final OrderRepository orderRepository;
    private final OrderItemRepository orderItemRepository;
    private final CountryPhoneService countryPhoneService;
    private final PaymentService paymentService;
    private final PaymentRepository paymentRepository;
    private final OrderStatusHistoryRepository orderStatusHistoryRepository;
    private final ApplicationEventPublisher eventPublisher;

    public OrderService(
            CartRepository cartRepository,
            CartItemRepository cartItemRepository,
            ProductRepository productRepository,
            AddressRepository addressRepository,
            OrderRepository orderRepository,
            OrderItemRepository orderItemRepository,
            CountryPhoneService countryPhoneService,
            PaymentService paymentService,
            PaymentRepository paymentRepository,
            OrderStatusHistoryRepository orderStatusHistoryRepository,
            ApplicationEventPublisher eventPublisher) {
        this.cartRepository = cartRepository;
        this.cartItemRepository = cartItemRepository;
        this.productRepository = productRepository;
        this.addressRepository = addressRepository;
        this.orderRepository = orderRepository;
        this.orderItemRepository = orderItemRepository;
        this.countryPhoneService = countryPhoneService;
        this.paymentService = paymentService;
        this.paymentRepository = paymentRepository;
        this.orderStatusHistoryRepository = orderStatusHistoryRepository;
        this.eventPublisher = eventPublisher;
    }

    @Transactional
    public OrderResponse checkout(User user, CheckoutRequest request) {
        Cart cart = cartRepository.findByUserId(user.getId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, "Your cart is empty."));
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
        order.setContactEmail(request.contactEmail());
        order.setContactPhone(normalizeRequiredPhone(request.contactPhone()));
        applyShippingAddress(order, user, request);
        PaymentService.PaymentResult paymentResult = applyPayment(order, request, total, user);
        order.setTotal(total);
        order.setSubtotal(total);

        order = orderRepository.save(order);
        recordStatus(order, null, OrderStatus.PENDING_PAYMENT, "Payment initiated.");

        Payment payment = new Payment();
        payment.setOrder(order);
        payment.setProvider(PaymentProvider.STRIPE);
        payment.setProviderPaymentId(paymentResult.paymentIntentId());
        payment.setAmount(total);
        payment.setCurrency(DEFAULT_CURRENCY);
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

        eventPublisher.publishEvent(new PaymentStatusRequested(order.getId(), paymentResult.status()));

        return toResponse(order);
    }

    @Transactional(readOnly = true)
    public OrderResponse findByIdForUser(User user, Long orderId) {
        Order order = orderRepository.findByIdAndUserId(orderId, user.getId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Order not found."));
        return toResponse(order);
    }

    private void applyShippingAddress(Order order, User user, CheckoutRequest request) {
        if (request.addressId() != null) {
            Address address = addressRepository.findByIdAndUserId(request.addressId(), user.getId())
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, "Address not found."));
            order.setShippingFirstName(address.getFirstName());
            order.setShippingLastName(address.getLastName());
            order.setShippingCompanyName(address.getCompanyName());
            order.setShippingAddressLine1(address.getAddressLine1());
            order.setShippingAddressLine2(address.getAddressLine2());
            order.setShippingCity(address.getCity());
            order.setShippingState(address.getState());
            order.setShippingPostalCode(address.getPostalCode());
            order.setShippingCountryCode(address.getCountryCode());
            validateShippingDetails(address.getPostalCode(), address.getCountryCode());
            order.setShippingPhone(null);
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

        order.setShippingFirstName(shipping.firstName());
        order.setShippingLastName(shipping.lastName());
        order.setShippingCompanyName(shipping.companyName());
        order.setShippingAddressLine1(shipping.addressLine1());
        order.setShippingAddressLine2(shipping.addressLine2());
        order.setShippingCity(shipping.city());
        order.setShippingState(shipping.state());
        order.setShippingPostalCode(shipping.postalCode().trim());
        order.setShippingCountryCode(shipping.countryCode().trim().toUpperCase(Locale.ROOT));
        order.setShippingPhone(null);
    }

    private PaymentService.PaymentResult applyPayment(Order order, CheckoutRequest request, BigDecimal total, User user) {
        String paymentMethod = request.paymentMethod() == null ? "" : request.paymentMethod().trim().toLowerCase();
        if (!"card".equals(paymentMethod)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Card payment is required.");
        }
        order.setPaymentMethod(paymentMethod);

        PaymentService.PaymentResult paymentResult = paymentService.getPaymentResult(request.paymentIntentId(), total, user);
        order.setPaymentReference(paymentResult.paymentIntentId());
        order.setStatus(OrderStatus.PENDING_PAYMENT);
        return paymentResult;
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

    private OrderResponse toResponse(Order order) {
        List<OrderItemResponse> items = orderItemRepository.findByOrderIdOrderByIdAsc(order.getId()).stream()
                .map(OrderItemResponse::from)
                .toList();
        return OrderResponse.from(order, items);
    }

    private void recordStatus(Order order, OrderStatus oldStatus, OrderStatus newStatus, String note) {
        OrderStatusHistory history = new OrderStatusHistory();
        history.setOrder(order);
        history.setOldStatus(oldStatus);
        history.setNewStatus(newStatus);
        history.setNote(note);
        orderStatusHistoryRepository.save(history);
    }
}
