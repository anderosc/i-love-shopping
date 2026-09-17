package com.backend.controller;

import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.core.oidc.user.OidcUser;
import org.springframework.web.bind.annotation.CookieValue;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.backend.dto.CartItemQuantityRequest;
import com.backend.dto.CartItemRequest;
import com.backend.dto.CartResponse;
import com.backend.entity.User;
import com.backend.repository.UserRepository;
import com.backend.service.cart.CartService;
import com.backend.service.cart.CartService.CartMutationResult;
import com.backend.service.cart.GuestCartCookieService;

import jakarta.servlet.http.HttpServletResponse;

@RestController
@RequestMapping("/api/cart")
public class CartController {
    private final CartService cartService;
    private final GuestCartCookieService guestCartCookieService;
    private final UserRepository userRepository;

    public CartController(
            CartService cartService,
            GuestCartCookieService guestCartCookieService,
            UserRepository userRepository) {
        this.cartService = cartService;
        this.guestCartCookieService = guestCartCookieService;
        this.userRepository = userRepository;
    }

    @GetMapping
    public CartResponse view(
            Authentication authentication,
            @CookieValue(name = GuestCartCookieService.COOKIE_NAME, required = false) String guestToken) {
        return cartService.view(findAuthenticatedUser(authentication), guestToken);
    }

    @PostMapping("/items")
    public CartResponse addItem(
            Authentication authentication,
            @CookieValue(name = GuestCartCookieService.COOKIE_NAME, required = false) String guestToken,
            @RequestBody CartItemRequest request,
            HttpServletResponse response) {
        CartMutationResult result = cartService.addItem(
                findAuthenticatedUser(authentication), guestToken, request.productId(), request.quantity());
        applyGuestToken(response, result);
        return result.cart();
    }

    @PutMapping("/items/{productId}")
    public CartResponse updateItem(
            Authentication authentication,
            @CookieValue(name = GuestCartCookieService.COOKIE_NAME, required = false) String guestToken,
            @PathVariable Long productId,
            @RequestBody CartItemQuantityRequest request) {
        return cartService.updateItemQuantity(
                        findAuthenticatedUser(authentication), guestToken, productId, request.quantity())
                .cart();
    }

    @DeleteMapping("/items/{productId}")
    public CartResponse removeItem(
            Authentication authentication,
            @CookieValue(name = GuestCartCookieService.COOKIE_NAME, required = false) String guestToken,
            @PathVariable Long productId) {
        return cartService.removeItem(findAuthenticatedUser(authentication), guestToken, productId).cart();
    }

    @DeleteMapping
    public void clear(
            Authentication authentication,
            @CookieValue(name = GuestCartCookieService.COOKIE_NAME, required = false) String guestToken,
            HttpServletResponse response) {
        User user = findAuthenticatedUser(authentication);
        cartService.clear(user, guestToken);
        if (user == null && guestToken != null && !guestToken.isBlank()) {
            guestCartCookieService.clear(response);
        }
    }

    private void applyGuestToken(HttpServletResponse response, CartMutationResult result) {
        if (result.newGuestToken() != null) {
            guestCartCookieService.add(response, result.newGuestToken());
        }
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
