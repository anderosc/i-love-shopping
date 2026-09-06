package com.backend.service.auth;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseCookie;
import org.springframework.stereotype.Service;

import jakarta.servlet.http.HttpServletResponse;

@Service
public class RefreshTokenCookieService {
    private final long refreshTokenLifetimeSeconds;
    private final boolean secure;

    public RefreshTokenCookieService(
            @Value("${jwt.refresh-expiry-seconds:604800}") long refreshTokenLifetimeSeconds,
            @Value("${app.cookie-secure:false}") boolean secure) {
        this.refreshTokenLifetimeSeconds = refreshTokenLifetimeSeconds;
        this.secure = secure;
    }

    public void add(HttpServletResponse response, String rawRefreshToken) {
        response.addHeader("Set-Cookie", ResponseCookie.from("refresh_token", rawRefreshToken)
                .httpOnly(true)
                .secure(secure)
                .sameSite("Lax")
                .path("/")
                .maxAge(refreshTokenLifetimeSeconds)
                .build()
                .toString());
    }

    public void clear(HttpServletResponse response) {
        response.addHeader("Set-Cookie", ResponseCookie.from("refresh_token", "")
                .httpOnly(true)
                .secure(secure)
                .sameSite("Lax")
                .path("/")
                .maxAge(0)
                .build()
                .toString());
    }
}
