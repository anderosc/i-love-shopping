package com.backend.security;

import java.util.Set;

import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.core.oidc.user.OidcUser;
import org.springframework.stereotype.Component;

import com.backend.entity.User;
import com.backend.repository.UserRepository;

@Component("adminAccessChecker")
public class AdminAccessChecker {
    private static final Set<String> ADMIN_ROLES = Set.of("ROLE_ADMIN");

    private final UserRepository userRepository;

    public AdminAccessChecker(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    public boolean isAdminWithTwoFactor(Authentication authentication) {
        if (authentication == null || !authentication.isAuthenticated()) {
            return false;
        }

        if (!authentication.getAuthorities().stream()
                .anyMatch(grantedAuthority -> ADMIN_ROLES.contains(grantedAuthority.getAuthority()))) {
            return false;
        }

        User user = resolveUser(authentication);
        return user != null && user.getUser2FA() != null && Boolean.TRUE.equals(user.getUser2FA().isEnabled());
    }

    public boolean requiresAdminTwoFactor(Authentication authentication) {
        if (authentication == null || !authentication.isAuthenticated()) {
            return false;
        }

        if (!authentication.getAuthorities().stream()
                .anyMatch(grantedAuthority -> ADMIN_ROLES.contains(grantedAuthority.getAuthority()))) {
            return false;
        }

        User user = resolveUser(authentication);
        return user == null || user.getUser2FA() == null || !user.getUser2FA().isEnabled();
    }

    private User resolveUser(Authentication authentication) {
        if (authentication.getPrincipal() instanceof OidcUser oidcUser) {
            return userRepository
                    .findByProviderAndProviderSubject("google", oidcUser.getSubject())
                    .or(() -> userRepository.findByEmail(oidcUser.getEmail()))
                    .orElse(null);
        }

        return userRepository.findByEmail(authentication.getName()).orElse(null);
    }
}
