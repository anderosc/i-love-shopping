package com.backend.service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import com.backend.dto.PaymentIntentResponse;
import com.backend.entity.CartItem;
import com.backend.entity.PaymentStatus;
import com.backend.entity.User;
import com.backend.repository.CartItemRepository;
import com.backend.repository.CartRepository;
import com.stripe.Stripe;
import com.stripe.exception.StripeException;
import com.stripe.model.PaymentIntent;
import com.stripe.param.PaymentIntentCreateParams;

@Service
public class PaymentService {
    private final CartRepository cartRepository;
    private final CartItemRepository cartItemRepository;
    private final String stripeSecretKey;

    public PaymentService(
            CartRepository cartRepository,
            CartItemRepository cartItemRepository,
            @org.springframework.beans.factory.annotation.Value("${stripe.secret-key}") String stripeSecretKey) {
        this.cartRepository = cartRepository;
        this.cartItemRepository = cartItemRepository;
        this.stripeSecretKey = stripeSecretKey;
    }

    public PaymentIntentResponse createPaymentIntent(User user) {
        configureStripe();
        List<CartItem> cartItems = cartRepository.findByUserId(user.getId())
                .map(cart -> cartItemRepository.findByCartIdOrderByCreatedAtAsc(cart.getId()))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, "Your cart is empty."));
        if (cartItems.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Your cart is empty.");
        }

        BigDecimal total = cartItems.stream()
                .map(item -> item.getProduct().getPrice().multiply(BigDecimal.valueOf(item.getQuantity())))
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        try {
            PaymentIntent intent = PaymentIntent.create(PaymentIntentCreateParams.builder()
                    .setAmount(toMinorUnits(total))
                    .setCurrency("eur")
                    .addPaymentMethodType("card")
                    .putMetadata("userId", user.getId().toString())
                    .build());
            return new PaymentIntentResponse(intent.getClientSecret());
        } catch (StripeException exception) {
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "Could not initialize card payment.");
        }
    }

    public PaymentResult getPaymentResult(String paymentIntentId, BigDecimal expectedTotal, User user) {
        configureStripe();
        if (paymentIntentId == null || paymentIntentId.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Card payment confirmation is required.");
        }

        try {
            PaymentIntent intent = PaymentIntent.retrieve(paymentIntentId);
            if (intent.getAmount() != toMinorUnits(expectedTotal)
                    || !user.getId().toString().equals(intent.getMetadata().get("userId"))) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Card payment could not be verified.");
            }
            return new PaymentResult(intent.getId(), switch (intent.getStatus()) {
                case "succeeded" -> PaymentStatus.SUCCESSFUL;
                case "processing", "requires_action", "requires_confirmation" -> PaymentStatus.PENDING;
                default -> PaymentStatus.FAILED;
            });
        } catch (StripeException exception) {
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "Could not verify card payment.");
        }
    }

    private void configureStripe() {
        if (stripeSecretKey == null || stripeSecretKey.isBlank()) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Card payments are not configured.");
        }
        Stripe.apiKey = stripeSecretKey;
    }

    private long toMinorUnits(BigDecimal amount) {
        return amount.movePointRight(2).setScale(0, RoundingMode.HALF_UP).longValueExact();
    }

    public record PaymentResult(String paymentIntentId, PaymentStatus status) {
    }
}
