package com.backend.service.auth;

import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import com.backend.entity.RefreshToken;
import com.backend.entity.User;
import com.backend.repository.RefreshTokenRepository;
import com.backend.repository.UserRepository;

class RefreshTokenServiceTest {

    private RefreshTokenRepository refreshTokenRepository;
    private RefreshTokenService refreshTokenService;

    @BeforeEach
    void setUp() {
        refreshTokenRepository = mock(RefreshTokenRepository.class);
        UserRepository userRepository = mock(UserRepository.class);
        refreshTokenService = new RefreshTokenService(refreshTokenRepository, userRepository);
        ReflectionTestUtils.setField(refreshTokenService, "refreshTokenLifetimeSeconds", 3600L);
    }

    @Test
    void rotatesTokenAndRevokesTheTokenThatWasUsed() {
        RefreshToken current = validToken();
        when(refreshTokenRepository.findByTokenHashForUpdate(any())).thenReturn(Optional.of(current));
        when(refreshTokenRepository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));

        RefreshTokenService.RotatedRefreshToken rotated = refreshTokenService.rotate("current-token");

        assertTrue(current.getRevokedAt() != null);
        assertNotEquals("current-token", rotated.refreshToken().rawToken());
        verify(refreshTokenRepository).save(current);
    }

    @Test
    void rejectsReuseOfAnAlreadyRevokedTokenAndRevokesItsFamily() {
        RefreshToken current = validToken();
        current.setRevokedAt(Instant.now());
        when(refreshTokenRepository.findByTokenHashForUpdate(any())).thenReturn(Optional.of(current));

        assertThrows(RefreshTokenService.InvalidRefreshTokenException.class,
                () -> refreshTokenService.rotate("reused-token"));

        verify(refreshTokenRepository).revokeFamily(
                org.mockito.ArgumentMatchers.eq(current.getFamilyId()),
                org.mockito.ArgumentMatchers.any(Instant.class));
    }

    private RefreshToken validToken() {
        User user = new User();
        user.setEmail("shopper@example.com");
        RefreshToken token = new RefreshToken();
        token.setUser(user);
        token.setFamilyId(UUID.randomUUID());
        token.setExpiresAt(Instant.now().plusSeconds(300));
        return token;
    }
}
