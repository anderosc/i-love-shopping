package com.backend.service.cart;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseCookie;
import org.springframework.stereotype.Service;

import jakarta.servlet.http.HttpServletResponse;

@Service
public class GuestCartCookieService {
    public static final String COOKIE_NAME = "guest_cart_token";

    private final long guestCartLifetimeSeconds;
    private final boolean secure;

    public GuestCartCookieService(
            @Value("${cart.guest-expiry-seconds:2592000}") long guestCartLifetimeSeconds,
            @Value("${app.cookie-secure:false}") boolean secure) {
        this.guestCartLifetimeSeconds = guestCartLifetimeSeconds;
        this.secure = secure;
    }

    public void add(HttpServletResponse response, String rawGuestToken) {
        response.addHeader("Set-Cookie", ResponseCookie.from(COOKIE_NAME, rawGuestToken)
                .httpOnly(true)
                .secure(secure)
                .sameSite("Lax")
                .path("/")
                .maxAge(guestCartLifetimeSeconds)
                .build()
                .toString());
    }

    public void clear(HttpServletResponse response) {
        response.addHeader("Set-Cookie", ResponseCookie.from(COOKIE_NAME, "")
                .httpOnly(true)
                .secure(secure)
                .sameSite("Lax")
                .path("/")
                .maxAge(0)
                .build()
                .toString());
    }
}
