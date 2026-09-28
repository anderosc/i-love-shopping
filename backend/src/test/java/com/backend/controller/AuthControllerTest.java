package com.backend.controller;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.springframework.core.io.ResourceLoader;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.util.ReflectionTestUtils;

import com.backend.dto.LoginRequestDto;
import com.backend.dto.LoginResponseDto;
import com.backend.entity.User;
import com.backend.entity.User2FA;
import com.backend.repository.UserRepository;
import com.backend.service.auth.JwtService;
import com.backend.service.auth.RefreshTokenCookieService;
import com.backend.service.auth.RefreshTokenService;

import jakarta.servlet.http.HttpServletResponse;

class AuthControllerTest {

    @Test
    void loginMarksAdminWithoutTwoFactorAsPendingActivation() {
        AuthenticationManager authenticationManager = mock(AuthenticationManager.class);
        JwtService jwtService = mock(JwtService.class);
        RefreshTokenService refreshTokenService = mock(RefreshTokenService.class);
        RefreshTokenCookieService refreshTokenCookieService = mock(RefreshTokenCookieService.class);
        UserRepository userRepository = mock(UserRepository.class);
        ResourceLoader resourceLoader = mock(ResourceLoader.class);

        AuthController controller = new AuthController(resourceLoader);
        ReflectionTestUtils.setField(controller, "authenticationManager", authenticationManager);
        ReflectionTestUtils.setField(controller, "jwtService", jwtService);
        ReflectionTestUtils.setField(controller, "refreshTokenService", refreshTokenService);
        ReflectionTestUtils.setField(controller, "refreshTokenCookieService", refreshTokenCookieService);
        ReflectionTestUtils.setField(controller, "userRepository", userRepository);

        LoginRequestDto request = new LoginRequestDto();
        request.setEmail("admin@example.com");
        request.setPassword("SecurePass1");

        Authentication authentication = new UsernamePasswordAuthenticationToken(
                "admin@example.com",
                "SecurePass1",
                List.of(new SimpleGrantedAuthority("ROLE_ADMIN")));

        User user = new User();
        user.setEmail("admin@example.com");
        User2FA user2FA = new User2FA();
        user2FA.setEnabled(false);
        user.setUser2FA(user2FA);

        when(authenticationManager.authenticate(any())).thenReturn(authentication);
        when(userRepository.findByEmail("admin@example.com")).thenReturn(Optional.of(user));
        when(jwtService.generateToken(authentication)).thenReturn("access-token");
        when(refreshTokenService.issue(authentication)).thenReturn(new RefreshTokenService.IssuedRefreshToken("refresh-token", Instant.now()));

        LoginResponseDto response = controller.login(request, mock(HttpServletResponse.class));

        assertEquals("access-token", response.getAccessToken());
        assertTrue(response.isRequiresAdminTwoFactor());
        verify(refreshTokenCookieService).add(any(HttpServletResponse.class), eq("refresh-token"));
    }
}
