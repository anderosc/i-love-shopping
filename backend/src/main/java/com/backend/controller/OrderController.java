package com.backend.controller;

import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.core.oidc.user.OidcUser;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.backend.dto.CheckoutRequest;
import com.backend.dto.OrderResponse;
import com.backend.entity.User;
import com.backend.repository.UserRepository;
import com.backend.service.OrderService;

@RestController
@RequestMapping("/api/orders")
public class OrderController {
    private final OrderService orderService;
    private final UserRepository userRepository;

    public OrderController(OrderService orderService, UserRepository userRepository) {
        this.orderService = orderService;
        this.userRepository = userRepository;
    }

    @PostMapping
    public OrderResponse checkout(Authentication authentication, @RequestBody CheckoutRequest request) {
        return orderService.checkout(findAuthenticatedUser(authentication), request);
    }

    @GetMapping("/{id}")
    public OrderResponse findById(Authentication authentication, @PathVariable Long id) {
        return orderService.findByIdForUser(findAuthenticatedUser(authentication), id);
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
