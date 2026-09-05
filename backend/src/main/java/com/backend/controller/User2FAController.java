package com.backend.controller;

import java.time.LocalDateTime;

import com.backend.dto.User2FADto;
import com.backend.dto.User2FAActivationDto;
import com.backend.dto.User2FASetupDto;
import com.backend.dto.User2FAVerifyRequestDto;
import com.backend.dto.LoginResponseDto;
import com.backend.entity.User;
import com.backend.repository.UserRepository;
import com.backend.service.TwoFactorService;
import com.backend.service.auth.JwtService;

import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.core.oidc.user.OidcUser;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/2fa")
public class User2FAController {
    private final UserRepository userRepository;
    private final TwoFactorService twoFactorService;
    private final JwtService jwtService;

    public User2FAController(
            UserRepository userRepository,
            TwoFactorService twoFactorService,
            JwtService jwtService) {
        this.userRepository = userRepository;
        this.twoFactorService = twoFactorService;
        this.jwtService = jwtService;
    }

    @GetMapping("/status")
    public User2FADto getStatus(Authentication authentication) {
        return User2FADto.fromUser(findAuthenticatedUser(authentication));
    }

    @PostMapping("/setup")
    public User2FASetupDto setup(Authentication authentication) {
        return twoFactorService.createSetup(findAuthenticatedUser(authentication));
    }

    @PostMapping("/verify")
    public ResponseEntity<?> verify(
            Authentication authentication,
            @RequestBody User2FAVerifyRequestDto request) {
        User user = findAuthenticatedUser(authentication);

        if (!twoFactorService.verify(user.getUser2FA(), request.getCode())) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body("Invalid authenticator code.");
        }

        user.getUser2FA().setEnabled(true);
        user.getUser2FA().setEnabledAt(LocalDateTime.now());
        userRepository.save(user);
        return ResponseEntity.ok(new User2FAActivationDto(
                true,
                user.getUser2FA().getEnabledAt(),
                twoFactorService.createRecoveryCodes(user)));
    }

    @PostMapping("/login/verify")
    public ResponseEntity<?> verifyLoginCode(
            Authentication authentication,
            @RequestBody User2FAVerifyRequestDto request) {
        if (!(authentication.getPrincipal() instanceof Jwt jwt)
                || !Boolean.TRUE.equals(jwt.getClaim("twoFactorPending"))) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body("A 2FA login challenge is required.");
        }

        User user = findAuthenticatedUser(authentication);
        if (!twoFactorService.verifyTotpOrRecoveryCode(user, request.getCode())) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body("Invalid authenticator code.");
        }

        return ResponseEntity.ok(new LoginResponseDto(
                jwtService.generateToken(authentication),
                false,
                null));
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
