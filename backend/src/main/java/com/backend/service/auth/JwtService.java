package com.backend.service.auth;

import java.time.Instant;

import java.util.List;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Service;

import com.backend.entity.RevokedAccessToken;
import com.backend.repository.RevokedAccessTokenRepository;

@Service
public class JwtService {

    @Autowired
    private JwtEncoder jwtEncoder;

    @Autowired
    private RevokedAccessTokenRepository revokedAccessTokenRepository;

    @Value("${jwt.issuer}")
    private String issuer;

    @Value("${jwt.expiry}")
    private Long expiry;

    public String generateToken(Authentication authentication) {
        return generateToken(authentication, false, expiry);
    }

    public String generateTwoFactorChallenge(Authentication authentication) {
        return generateToken(authentication, true, 300L);
    }

    public void revokeAccessToken(Authentication authentication) {
        if (!(authentication.getPrincipal() instanceof Jwt jwt) || jwt.getId() == null) {
            return;
        }
        revokedAccessTokenRepository.save(new RevokedAccessToken(jwt.getId(), jwt.getExpiresAt()));
    }

    private String generateToken(
            Authentication authentication,
            boolean twoFactorPending,
            long tokenLifetimeSeconds) {
        Instant now = Instant.now();

        List<String> authorities =
                authentication.getAuthorities()
                        .stream()
                        .map(GrantedAuthority::getAuthority)
                        .toList();

        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer(issuer)
                .issuedAt(now)
                .id(UUID.randomUUID().toString())
                .expiresAt(
                        now.plusSeconds(tokenLifetimeSeconds)
                )
                .subject(
                        authentication.getName()
                )
                .claim(
                        "authorities",
                        authorities
                )
                .claim("twoFactorPending", twoFactorPending)
                .build();

        Jwt jwt = jwtEncoder.encode(
                JwtEncoderParameters.from(claims)
        );

        return jwt.getTokenValue();
    }
}
