package com.backend.service.auth;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Instant;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.test.util.ReflectionTestUtils;

import com.backend.entity.RevokedAccessToken;
import com.backend.repository.RevokedAccessTokenRepository;

class JwtServiceTest {

    private JwtEncoder jwtEncoder;
    private RevokedAccessTokenRepository revokedAccessTokenRepository;
    private JwtService jwtService;

    @BeforeEach
    void setUp() {
        jwtEncoder = mock(JwtEncoder.class);
        revokedAccessTokenRepository = mock(RevokedAccessTokenRepository.class);
        jwtService = new JwtService();
        ReflectionTestUtils.setField(jwtService, "jwtEncoder", jwtEncoder);
        ReflectionTestUtils.setField(jwtService, "revokedAccessTokenRepository", revokedAccessTokenRepository);
        ReflectionTestUtils.setField(jwtService, "issuer", "https://i-love-shopping.test");
        ReflectionTestUtils.setField(jwtService, "expiry", 900L);
        when(jwtEncoder.encode(any())).thenReturn(Jwt.withTokenValue("signed-token")
                .header("alg", "HS256")
                .subject("shopper@example.com")
                .issuedAt(Instant.now())
                .expiresAt(Instant.now().plusSeconds(900))
                .build());
    }

    @Test
    void generatesSignedAccessTokenWithIdentityAuthoritiesAndConfiguredExpiry() {
        Instant before = Instant.now();

        String token = jwtService.generateToken(authentication());

        JwtClaimsSet claims = capturedClaims();
        assertEquals("signed-token", token);
        assertEquals("https://i-love-shopping.test", claims.getIssuer().toString());
        assertEquals("shopper@example.com", claims.getSubject());
        assertEquals(List.of("ROLE_USER"), claims.getClaimAsStringList("authorities"));
        assertFalse((Boolean) claims.getClaim("twoFactorPending"));
        assertTrue(claims.getExpiresAt().isAfter(before.plusSeconds(899)));
        assertFalse(claims.getExpiresAt().isAfter(Instant.now().plusSeconds(900)));
    }

    @Test
    void generatesShortLivedTwoFactorChallengeToken() {
        Instant before = Instant.now();

        jwtService.generateTwoFactorChallenge(authentication());

        JwtClaimsSet claims = capturedClaims();
        assertTrue((Boolean) claims.getClaim("twoFactorPending"));
        assertTrue(claims.getExpiresAt().isAfter(before.plusSeconds(299)));
        assertFalse(claims.getExpiresAt().isAfter(Instant.now().plusSeconds(300)));
    }

    @Test
    void revokesJwtByItsIdentifierUntilItExpires() {
        Instant expiresAt = Instant.now().plusSeconds(900);
        Jwt token = Jwt.withTokenValue("access-token")
                .header("alg", "HS256")
                .claim("jti", "token-id")
                .subject("shopper@example.com")
                .issuedAt(Instant.now())
                .expiresAt(expiresAt)
                .build();

        jwtService.revokeAccessToken(new UsernamePasswordAuthenticationToken(token, null));

        ArgumentCaptor<RevokedAccessToken> revokedToken = ArgumentCaptor.forClass(RevokedAccessToken.class);
        verify(revokedAccessTokenRepository).save(revokedToken.capture());
        assertEquals("token-id", revokedToken.getValue().getTokenId());
        assertEquals(expiresAt, revokedToken.getValue().getExpiresAt());
    }

    private JwtClaimsSet capturedClaims() {
        ArgumentCaptor<JwtEncoderParameters> parameters = ArgumentCaptor.forClass(JwtEncoderParameters.class);
        verify(jwtEncoder).encode(parameters.capture());
        return parameters.getValue().getClaims();
    }

    private UsernamePasswordAuthenticationToken authentication() {
        return new UsernamePasswordAuthenticationToken("shopper@example.com", null,
                List.of(new SimpleGrantedAuthority("ROLE_USER")));
    }
}
