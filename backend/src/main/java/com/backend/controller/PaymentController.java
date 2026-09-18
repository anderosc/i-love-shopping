package com.backend.controller;

import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.core.oidc.user.OidcUser;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.CookieValue;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.backend.dto.PaymentIntentRequest;
import com.backend.dto.PaymentIntentResponse;
import com.backend.entity.User;
import com.backend.repository.UserRepository;
import com.backend.service.PaymentService;
import com.backend.service.cart.GuestCartCookieService;

@RestController
@RequestMapping("/api/payments")
public class PaymentController {
    private final PaymentService paymentService;
    private final UserRepository userRepository;

    public PaymentController(PaymentService paymentService, UserRepository userRepository) {
        this.paymentService = paymentService;
        this.userRepository = userRepository;
    }

    @PostMapping("/intent")
    public PaymentIntentResponse createPaymentIntent(
            Authentication authentication,
            @CookieValue(name = GuestCartCookieService.COOKIE_NAME, required = false) String guestToken,
            @RequestBody(required = false) PaymentIntentRequest request) {
        return paymentService.createPaymentIntent(
                findAuthenticatedUser(authentication),
                guestToken,
                request == null ? null : request.shippingMethodId());
    }

    private User findAuthenticatedUser(Authentication authentication) {
        if (authentication == null
                || !authentication.isAuthenticated()
                || authentication instanceof AnonymousAuthenticationToken) {
            return null;
        }
        if (authentication.getPrincipal() instanceof OidcUser oidcUser) {
            return userRepository
                    .findByProviderAndProviderSubject("google", oidcUser.getSubject())
                    .or(() -> userRepository.findByEmail(oidcUser.getEmail()))
                    .orElseThrow();
        }
        return userRepository.findByEmail(authentication.getName()).orElseThrow();
    }
}
