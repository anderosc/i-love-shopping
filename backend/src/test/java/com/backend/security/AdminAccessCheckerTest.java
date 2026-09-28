package com.backend.security;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;

import com.backend.entity.User;
import com.backend.entity.User2FA;
import com.backend.repository.UserRepository;

class AdminAccessCheckerTest {
    private UserRepository userRepository;
    private AdminAccessChecker checker;

    @BeforeEach
    void setUp() {
        userRepository = mock(UserRepository.class);
        checker = new AdminAccessChecker(userRepository);
    }

    @Test
    void deniesAnonymousAccess() {
        assertFalse(checker.isAdminWithTwoFactor(null));
        assertFalse(checker.requiresAdminTwoFactor(null));
    }

    @Test
    void nonAdminUsersAreNeverGrantedAdminAccessNorAskedForAdminTwoFactor() {
        Authentication authentication = authenticated("shopper@example.com", "ROLE_USER");

        assertFalse(checker.isAdminWithTwoFactor(authentication));
        assertFalse(checker.requiresAdminTwoFactor(authentication));
    }

    @Test
    void adminWithoutTwoFactorIsBlockedAndFlaggedForActivation() {
        User admin = user("admin@example.com", null);
        when(userRepository.findByEmail("admin@example.com")).thenReturn(Optional.of(admin));
        Authentication authentication = authenticated("admin@example.com", "ROLE_ADMIN");

        assertFalse(checker.isAdminWithTwoFactor(authentication));
        assertTrue(checker.requiresAdminTwoFactor(authentication));
    }

    @Test
    void adminWithDisabledTwoFactorSetupIsStillBlocked() {
        User2FA pendingSetup = new User2FA();
        pendingSetup.setEnabled(false);
        User admin = user("admin@example.com", pendingSetup);
        when(userRepository.findByEmail("admin@example.com")).thenReturn(Optional.of(admin));
        Authentication authentication = authenticated("admin@example.com", "ROLE_ADMIN");

        assertFalse(checker.isAdminWithTwoFactor(authentication));
        assertTrue(checker.requiresAdminTwoFactor(authentication));
    }

    @Test
    void adminWithEnabledTwoFactorIsGrantedAccess() {
        User2FA enabled = new User2FA();
        enabled.setEnabled(true);
        User admin = user("admin@example.com", enabled);
        when(userRepository.findByEmail("admin@example.com")).thenReturn(Optional.of(admin));
        Authentication authentication = authenticated("admin@example.com", "ROLE_ADMIN");

        assertTrue(checker.isAdminWithTwoFactor(authentication));
        assertFalse(checker.requiresAdminTwoFactor(authentication));
    }

    @Test
    void unknownAdminPrincipalIsTreatedAsMissingTwoFactor() {
        when(userRepository.findByEmail("ghost@example.com")).thenReturn(Optional.empty());
        Authentication authentication = authenticated("ghost@example.com", "ROLE_ADMIN");

        assertFalse(checker.isAdminWithTwoFactor(authentication));
        assertTrue(checker.requiresAdminTwoFactor(authentication));
    }

    private static Authentication authenticated(String email, String... roles) {
        List<SimpleGrantedAuthority> authorities = java.util.Arrays.stream(roles)
                .map(SimpleGrantedAuthority::new)
                .toList();
        return new UsernamePasswordAuthenticationToken(email, "n/a", authorities);
    }

    private static User user(String email, User2FA user2FA) {
        User user = new User();
        user.setId(1L);
        user.setEmail(email);
        user.setUser2FA(user2FA);
        return user;
    }
}
