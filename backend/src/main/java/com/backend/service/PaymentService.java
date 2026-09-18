package com.backend.service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import com.backend.dto.PaymentIntentResponse;
import com.backend.entity.CartItem;
import com.backend.entity.DeliveryOption;
import com.backend.entity.Payment;
import com.backend.entity.PaymentProvider;
import com.backend.entity.PaymentStatus;
import com.backend.entity.User;
import com.backend.repository.CartItemRepository;
import com.backend.repository.CartRepository;
import com.backend.repository.DeliveryOptionRepository;
import com.stripe.exception.ApiConnectionException;
import com.stripe.exception.CardException;
import com.stripe.exception.InvalidRequestException;
import com.stripe.exception.RateLimitException;
import com.stripe.Stripe;
import com.stripe.exception.StripeException;
import com.stripe.model.PaymentIntent;
import com.stripe.param.RefundCreateParams;
import com.stripe.param.PaymentIntentCreateParams;

@Service
public class PaymentService {
    private final CartRepository cartRepository;
    private final CartItemRepository cartItemRepository;
    private final DeliveryOptionRepository deliveryOptionRepository;
    private final String stripeSecretKey;

    public PaymentService(
            CartRepository cartRepository,
            CartItemRepository cartItemRepository,
            DeliveryOptionRepository deliveryOptionRepository,
            @org.springframework.beans.factory.annotation.Value("${stripe.secret-key}") String stripeSecretKey) {
        this.cartRepository = cartRepository;
        this.cartItemRepository = cartItemRepository;
        this.deliveryOptionRepository = deliveryOptionRepository;
        this.stripeSecretKey = stripeSecretKey;
    }

    public PaymentIntentResponse createPaymentIntent(User user, String rawGuestToken, UUID shippingMethodId) {
        configureStripe();
        var cart = resolveCart(user, rawGuestToken);
        List<CartItem> cartItems = cartItemRepository.findByCartIdOrderByCreatedAtAsc(cart.getId());
        if (cartItems.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Your cart is empty.");
        }
        DeliveryOption deliveryOption = resolveDeliveryOption(shippingMethodId);

        BigDecimal subtotal = cartItems.stream()
                .map(item -> item.getProduct().getPrice().multiply(BigDecimal.valueOf(item.getQuantity())))
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal shippingCost = deliveryOption.getPrice()
                .setScale(2, RoundingMode.HALF_UP);
        BigDecimal total = subtotal.add(shippingCost).setScale(2, RoundingMode.HALF_UP);

        try {
            PaymentIntent intent = PaymentIntent.create(PaymentIntentCreateParams.builder()
                    .setAmount(toMinorUnits(total))
                    .setCurrency("eur")
                    .addPaymentMethodType("card")
                    .putAllMetadata(buildPaymentMetadata(cart.getId(), user, deliveryOption.getId()))
                    .build());
            return new PaymentIntentResponse(intent.getClientSecret());
        } catch (ApiConnectionException exception) {
            throw new ResponseStatusException(HttpStatus.GATEWAY_TIMEOUT, "Payment gateway timed out while starting the card payment.");
        } catch (RateLimitException exception) {
            throw new ResponseStatusException(HttpStatus.TOO_MANY_REQUESTS, "The payment gateway is temporarily busy. Please try again.");
        } catch (StripeException exception) {
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "Could not initialize card payment.");
        }
    }

    public PaymentResult getPaymentResult(String paymentIntentId, BigDecimal expectedTotal, User user, String rawGuestToken) {
        configureStripe();
        if (paymentIntentId == null || paymentIntentId.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Card payment confirmation is required.");
        }

        var cart = resolveCart(user, rawGuestToken);

        try {
            PaymentIntent intent = PaymentIntent.retrieve(paymentIntentId);
            if (intent.getAmount() != toMinorUnits(expectedTotal)
                    || !String.valueOf(cart.getId()).equals(intent.getMetadata().get("cartId"))) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Card payment could not be verified.");
            }
            return switch (intent.getStatus()) {
                case "succeeded" -> PaymentResult.success(intent.getId());
                case "processing", "requires_action", "requires_confirmation" -> PaymentResult.pending(intent.getId());
                default -> PaymentResult.failure(intent.getId(), classifyFailureCode(intent), classifyFailureMessage(intent));
            };
        } catch (ApiConnectionException exception) {
            return PaymentResult.failure(paymentIntentId, "payment_gateway_timeout", "The payment gateway timed out while verifying the payment.");
        } catch (RateLimitException exception) {
            return PaymentResult.failure(paymentIntentId, "payment_gateway_busy", "The payment gateway is temporarily busy. Please try again.");
        } catch (CardException exception) {
            return PaymentResult.failure(paymentIntentId, classifyCardFailureCode(exception), classifyCardFailureMessage(exception));
        } catch (InvalidRequestException exception) {
            return PaymentResult.failure(paymentIntentId, "payment_request_invalid", "The payment request could not be validated.");
        } catch (StripeException exception) {
            return PaymentResult.failure(paymentIntentId, "payment_gateway_error", "The payment gateway could not complete the payment.");
        }
    }

    public String refundPayment(Payment payment, BigDecimal amount, String reason) {
        configureStripe();
        if (payment.getProvider() != PaymentProvider.STRIPE) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Refunds are only available for Stripe payments.");
        }
        if (payment.getProviderPaymentId() == null || payment.getProviderPaymentId().isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "The payment does not have a provider reference.");
        }

        try {
            com.stripe.model.Refund refund = com.stripe.model.Refund.create(RefundCreateParams.builder()
                    .setPaymentIntent(payment.getProviderPaymentId())
                    .setAmount(toMinorUnits(amount))
                    .setReason(RefundCreateParams.Reason.REQUESTED_BY_CUSTOMER)
                    .putMetadata("paymentId", payment.getId().toString())
                    .putMetadata("reason", reason == null ? "" : reason)
                    .build());
            return refund.getId();
        } catch (ApiConnectionException exception) {
            throw new ResponseStatusException(HttpStatus.GATEWAY_TIMEOUT, "Payment gateway timed out while processing the refund.");
        } catch (RateLimitException exception) {
            throw new ResponseStatusException(HttpStatus.TOO_MANY_REQUESTS, "The payment gateway is temporarily busy. Please try again.");
        } catch (StripeException exception) {
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "Could not process the refund.");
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

    private com.backend.entity.Cart resolveCart(User user, String rawGuestToken) {
        if (user != null) {
            return cartRepository.findByUserId(user.getId())
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, "Your cart is empty."));
        }
        if (rawGuestToken == null || rawGuestToken.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Your cart is empty.");
        }
        String hashedToken = hashGuestToken(rawGuestToken);
        return cartRepository.findByGuestTokenHash(hashedToken)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, "Your cart is empty."));
    }

    private Map<String, String> buildPaymentMetadata(Long cartId, User user, UUID shippingMethodId) {
        if (user == null) {
            return Map.of(
                    "cartId", String.valueOf(cartId),
                    "checkoutType", "guest",
                    "shippingMethodId", shippingMethodId.toString());
        }
        return Map.of(
                "cartId", String.valueOf(cartId),
                "checkoutType", "user",
                "userId", String.valueOf(user.getId()),
                "shippingMethodId", shippingMethodId.toString());
    }

    private DeliveryOption resolveDeliveryOption(UUID shippingMethodId) {
        if (shippingMethodId != null) {
            return deliveryOptionRepository.findById(shippingMethodId)
                    .filter(DeliveryOption::isActive)
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, "Delivery option not found."));
        }

        return deliveryOptionRepository.findByActiveTrueOrderByNameAsc().stream()
                .findFirst()
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.SERVICE_UNAVAILABLE,
                        "No delivery options are available right now."));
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

    static PaymentFailureDetails cardFailure(String declineCode, String code, String providerMessage) {
        String failureCode = declineCode != null && !declineCode.isBlank() ? declineCode : code;
        if (failureCode == null || failureCode.isBlank()) {
            return new PaymentFailureDetails("payment_failed",
                    providerMessage == null || providerMessage.isBlank()
                            ? "The payment provider did not complete the payment."
                            : providerMessage);
        }

        return switch (failureCode) {
            case "insufficient_funds" -> new PaymentFailureDetails(
                    failureCode,
                    "The card does not have enough funds to complete the payment.");
            case "invalid_number" -> new PaymentFailureDetails(
                    failureCode,
                    "The card number is invalid.");
            case "expired_card" -> new PaymentFailureDetails(
                    failureCode,
                    "The card has expired.");
            default -> new PaymentFailureDetails(
                    "payment_failed",
                    providerMessage == null || providerMessage.isBlank()
                            ? "The payment provider did not complete the payment."
                            : providerMessage);
        };
    }

    static PaymentFailureDetails gatewayTimeout(String providerMessage) {
        return new PaymentFailureDetails(
                "payment_gateway_timeout",
                providerMessage == null || providerMessage.isBlank()
                        ? "The payment gateway timed out while verifying the payment."
                        : providerMessage);
    }

    private String classifyFailureCode(PaymentIntent intent) {
        return cardFailure(
                intent.getLastPaymentError() == null ? null : intent.getLastPaymentError().getDeclineCode(),
                intent.getLastPaymentError() == null ? null : intent.getLastPaymentError().getCode(),
                intent.getLastPaymentError() == null ? null : intent.getLastPaymentError().getMessage()).failureCode();
    }

    private String classifyFailureMessage(PaymentIntent intent) {
        return cardFailure(
                intent.getLastPaymentError() == null ? null : intent.getLastPaymentError().getDeclineCode(),
                intent.getLastPaymentError() == null ? null : intent.getLastPaymentError().getCode(),
                intent.getLastPaymentError() == null ? null : intent.getLastPaymentError().getMessage()).failureMessage();
    }

    private String classifyCardFailureCode(CardException exception) {
        return cardFailure(exception.getDeclineCode(), exception.getCode(), exception.getMessage()).failureCode();
    }

    private String classifyCardFailureMessage(CardException exception) {
        return cardFailure(exception.getDeclineCode(), exception.getCode(), exception.getMessage()).failureMessage();
    }

    public record PaymentResult(String paymentIntentId, PaymentStatus status, String failureCode, String failureMessage) {
        public static PaymentResult success(String paymentIntentId) {
            return new PaymentResult(paymentIntentId, PaymentStatus.SUCCESSFUL, null, null);
        }

        public static PaymentResult pending(String paymentIntentId) {
            return new PaymentResult(paymentIntentId, PaymentStatus.PENDING, null, null);
        }

        public static PaymentResult failure(String paymentIntentId, String failureCode, String failureMessage) {
            return new PaymentResult(paymentIntentId, PaymentStatus.FAILED, failureCode, failureMessage);
        }
    }

    record PaymentFailureDetails(String failureCode, String failureMessage) {
    }
}
