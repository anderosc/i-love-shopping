package com.backend.controller;

import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.backend.dto.LoginRequestDto;
import com.backend.dto.LoginResponseDto;
import com.backend.entity.User;
import com.backend.repository.UserRepository;
import com.backend.service.auth.JwtService;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.io.ResourceLoader;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.web.authentication.logout.SecurityContextLogoutHandler;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.CookieValue;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.http.HttpStatus;

import jakarta.validation.Valid;
import com.backend.service.auth.RefreshTokenService;
import com.backend.service.auth.RefreshTokenService.InvalidRefreshTokenException;
import com.backend.service.auth.RefreshTokenCookieService;

@RestController
@RequestMapping("/auth")
public class AuthController {

    @Autowired
    private AuthenticationManager authenticationManager;

     

    @Autowired
    private JwtService jwtService;

    @Autowired
    private RefreshTokenService refreshTokenService;

    @Autowired
    private RefreshTokenCookieService refreshTokenCookieService;

    @Autowired
    private UserRepository userRepository;

    private final ResourceLoader resourceLoader;

    public AuthController(ResourceLoader resourceLoader) {
        this.resourceLoader = resourceLoader;
    }
    
    @PostMapping("/login")
    public LoginResponseDto login(
            @Valid @RequestBody LoginRequestDto loginRequestDto,
            HttpServletResponse response) {

        Authentication authenticationRequest =
                UsernamePasswordAuthenticationToken.unauthenticated(
                        loginRequestDto.getEmail(),
                        loginRequestDto.getPassword()
                );

        Authentication authentication =
                authenticationManager.authenticate(authenticationRequest);

        User user = userRepository.findByEmail(authentication.getName()).orElseThrow();
        boolean isAdmin = authentication.getAuthorities().stream()
                .anyMatch(authority -> "ROLE_ADMIN".equals(authority.getAuthority()));

        if (user.getUser2FA() != null && user.getUser2FA().isEnabled()) {
            String challengeToken = jwtService.generateTwoFactorChallenge(authentication);
            return new LoginResponseDto(null, true, challengeToken);
        }

        String token = jwtService.generateToken(authentication);
        refreshTokenCookieService.add(response, refreshTokenService.issue(authentication).rawToken());

        if (isAdmin && (user.getUser2FA() == null || !user.getUser2FA().isEnabled())) {
            return new LoginResponseDto(token, false, null, true);
        }

        return new LoginResponseDto(token, false, null);
    }

    @PostMapping("/refresh")
    public LoginResponseDto refresh(
            @CookieValue(name = "refresh_token", required = false) String rawRefreshToken,
            HttpServletResponse response) {
        RefreshTokenService.RotatedRefreshToken rotated = refreshTokenService.rotate(rawRefreshToken);
        refreshTokenCookieService.add(response, rotated.refreshToken().rawToken());
        return new LoginResponseDto(
                jwtService.generateToken(rotated.authentication()),
                false,
                null);
    }

    @PostMapping("/logout")
    public ResponseEntity<Void> logout(
            HttpServletRequest request,
            HttpServletResponse response,
            Authentication authentication,
            @CookieValue(name = "refresh_token", required = false) String rawRefreshToken) {
        refreshTokenService.revoke(rawRefreshToken);
        if (authentication != null) {
            jwtService.revokeAccessToken(authentication);
        }
        new SecurityContextLogoutHandler().logout(request, response, authentication);
        refreshTokenCookieService.clear(response);
        return ResponseEntity.noContent().build();
    }

    @ExceptionHandler(InvalidRefreshTokenException.class)
    public ResponseEntity<String> handleInvalidRefreshToken(InvalidRefreshTokenException exception) {
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(exception.getMessage());
    }

}
