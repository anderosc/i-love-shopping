package com.backend.service.auth;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.oauth2.client.oidc.userinfo.OidcUserRequest;
import org.springframework.security.oauth2.client.oidc.userinfo.OidcUserService;
import org.springframework.security.oauth2.client.userinfo.OAuth2UserRequest;
import org.springframework.security.oauth2.client.userinfo.OAuth2UserService;
import org.springframework.security.oauth2.core.OAuth2AuthenticationException;
import org.springframework.security.oauth2.core.oidc.user.OidcUser;
import org.springframework.security.oauth2.core.user.OAuth2User;
import org.springframework.stereotype.Service;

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

        authService.registerOrUpdate(provider, oidcUser);

        return oidcUser;

    }


}
