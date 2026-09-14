package com.backend.config;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.time.Instant;
import java.util.Base64;

import javax.crypto.SecretKey;

import org.junit.jupiter.api.Test;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.JwtException;

import com.backend.repository.RevokedAccessTokenRepository;

class SecurityConfigJwtDecoderTest {

    private static final String ISSUER = "https://i-love-shopping.test";

    private final SecurityConfig securityConfig = new SecurityConfig();
    private final SecretKey secretKey = securityConfig.jwtSecretKey(
            Base64.getEncoder().encodeToString(new byte[32]));

    @Test
    void acceptsValidTokenAndRejectsMalformedToken() {
        RevokedAccessTokenRepository revokedTokens = mock(RevokedAccessTokenRepository.class);
        JwtDecoder decoder = securityConfig.jwtDecoder(secretKey, ISSUER, revokedTokens);

        assertDoesNotThrow(() -> decoder.decode(token(ISSUER, "token-id")));
        assertThrows(JwtException.class, () -> decoder.decode("not-a-jwt"));
    }

    @Test
    void rejectsExpiredAndWrongIssuerTokens() {
        RevokedAccessTokenRepository revokedTokens = mock(RevokedAccessTokenRepository.class);
        JwtDecoder decoder = securityConfig.jwtDecoder(secretKey, ISSUER, revokedTokens);

        assertThrows(JwtException.class, () -> decoder.decode(token(
                ISSUER, "expired-token", Instant.now().minusSeconds(120), Instant.now().minusSeconds(60))));
        assertThrows(JwtException.class, () -> decoder.decode(token(
                "https://untrusted.example", "wrong-issuer")));
    }

    @Test
    void rejectsTokenWhoseIdentifierHasBeenRevoked() {
        RevokedAccessTokenRepository revokedTokens = mock(RevokedAccessTokenRepository.class);
        when(revokedTokens.existsByTokenIdAndExpiresAtAfter(any(), any())).thenReturn(true);
        JwtDecoder decoder = securityConfig.jwtDecoder(secretKey, ISSUER, revokedTokens);

        assertThrows(JwtException.class, () -> decoder.decode(token(ISSUER, "revoked-token")));
    }

    private String token(String issuer, String id) {
        Instant now = Instant.now();
        return token(issuer, id, now, now.plusSeconds(300));
    }

    private String token(String issuer, String id, Instant issuedAt, Instant expiresAt) {
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer(issuer)
                .subject("shopper@example.com")
                .issuedAt(issuedAt)
                .expiresAt(expiresAt)
                .id(id)
                .build();
        JwtEncoder encoder = securityConfig.jwtEncoder(secretKey);
        return encoder.encode(JwtEncoderParameters.from(claims)).getTokenValue();
    }
}
