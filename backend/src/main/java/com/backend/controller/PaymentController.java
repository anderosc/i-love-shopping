package com.backend.controller;

import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.core.oidc.user.OidcUser;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.backend.dto.PaymentIntentResponse;
import com.backend.entity.User;
import com.backend.repository.UserRepository;
import com.backend.service.PaymentService;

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
    public PaymentIntentResponse createPaymentIntent(Authentication authentication) {
        return paymentService.createPaymentIntent(findAuthenticatedUser(authentication));
    }

    private User findAuthenticatedUser(Authentication authentication) {
        if (authentication.getPrincipal() instanceof OidcUser oidcUser) {
            return userRepository
                    .findByProviderAndProviderSubject("google", oidcUser.getSubject())
                    .or(() -> userRepository.findByEmail(oidcUser.getEmail()))
                    .orElseThrow();
        }
        return userRepository.findByEmail(authentication.getName()).orElseThrow();
    }
}
