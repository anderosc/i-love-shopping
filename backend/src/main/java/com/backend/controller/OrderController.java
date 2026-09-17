package com.backend.controller;

import java.time.LocalDate;
import java.util.List;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.core.oidc.user.OidcUser;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.backend.dto.CancelOrderRequest;
import com.backend.dto.CheckoutRequest;
import com.backend.dto.OrderDetailsResponse;
import com.backend.dto.OrderResponse;
import com.backend.dto.OrderSummaryResponse;
import com.backend.entity.User;
import com.backend.entity.OrderStatus;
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

    @GetMapping
    public List<OrderSummaryResponse> findAll(
            Authentication authentication,
            @RequestParam(required = false) OrderStatus status,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fromDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate toDate) {
        return orderService.findOrdersForUser(findAuthenticatedUser(authentication), status, fromDate, toDate);
    }

    @GetMapping("/{id}")
    public OrderDetailsResponse findById(Authentication authentication, @PathVariable Long id) {
        return orderService.findDetailsByIdForUser(findAuthenticatedUser(authentication), id);
    }

    @PostMapping("/{id}/cancel")
    public OrderDetailsResponse cancel(
            Authentication authentication,
            @PathVariable Long id,
            @RequestBody(required = false) CancelOrderRequest request) {
        return orderService.cancelOrderForUser(
                findAuthenticatedUser(authentication),
                id,
                request == null ? null : request.reason());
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
