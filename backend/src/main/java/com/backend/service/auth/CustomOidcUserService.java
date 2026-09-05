package com.backend.service.auth;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.oauth2.client.oidc.userinfo.OidcUserRequest;
import org.springframework.security.oauth2.client.oidc.userinfo.OidcUserService;
import org.springframework.security.oauth2.client.userinfo.OAuth2UserRequest;
import org.springframework.security.oauth2.client.userinfo.OAuth2UserService;
import org.springframework.security.oauth2.core.OAuth2AuthenticationException;
import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.security.oauth2.core.oidc.user.OidcUser;
import org.springframework.security.oauth2.core.user.OAuth2User;
import org.springframework.stereotype.Service;

import com.backend.entity.User;

import jakarta.annotation.Nullable;

@Service
public class CustomOidcUserService implements OAuth2UserService<OidcUserRequest, OidcUser> {

    
    private final AuthService authService;


    private final OidcUserService oidcUserService =
            new OidcUserService();

    public CustomOidcUserService(AuthService authService) {
        this.authService = authService;
    }

    @Override
    public @Nullable OidcUser loadUser(
            OidcUserRequest userRequest) throws OAuth2AuthenticationException{
        //Lets spring do the real oidc work
        OidcUser oidcUser = oidcUserService.loadUser(userRequest);

        String provider = userRequest.getClientRegistration().getRegistrationId();

        User user = authService.registerOrUpdate(provider, oidcUser);

        if (user.getUser2FA() != null && user.getUser2FA().isEnabled()) {
            throw new OAuth2AuthenticationException(
                    new OAuth2Error("two_factor_required"),
                    "This account has 2FA enabled. Sign in with email and password to verify your authenticator code.");
        }

        return oidcUser;

    }


}
