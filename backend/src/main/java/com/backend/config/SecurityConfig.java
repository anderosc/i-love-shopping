package com.backend.config;

import java.util.Base64;

import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;

import org.springframework.beans.factory.annotation.Value;
import java.util.List;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.ProviderManager;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.SimpleUrlAuthenticationFailureHandler;
import org.springframework.security.web.authentication.HttpStatusEntryPoint;
import org.springframework.security.web.access.HttpStatusAccessDeniedHandler;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.security.web.csrf.CookieCsrfTokenRepository;
import org.springframework.security.web.csrf.CsrfTokenRequestAttributeHandler;
import org.springframework.security.authorization.AuthorizationDecision;
import org.springframework.http.HttpStatus;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.oauth2.server.resource.authentication.JwtGrantedAuthoritiesConverter;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtValidators;
import org.springframework.security.oauth2.core.OAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2TokenValidatorResult;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;

import com.backend.service.CustomUserDetailsService;
import com.backend.service.auth.CustomOidcUserService;
import com.backend.service.auth.RefreshTokenCookieService;
import com.backend.service.auth.RefreshTokenService;
import com.backend.repository.RevokedAccessTokenRepository;
import com.backend.security.AdminAccessChecker;
import com.backend.security.RateLimitingFilter;

@Configuration
@EnableMethodSecurity
public class SecurityConfig {

    @Bean
    public PasswordEncoder passwordEncoder(){
        return new BCryptPasswordEncoder();
    }

    @Bean
    public DaoAuthenticationProvider authenticationProvider(CustomUserDetailsService userDetailsService, PasswordEncoder passwordEncoder){
        DaoAuthenticationProvider provider = new DaoAuthenticationProvider(userDetailsService);

        provider.setPasswordEncoder(passwordEncoder);
        return provider;
    }

    @Bean
    public SecurityFilterChain securityFilterChain(
            HttpSecurity httpSecurity,
            JwtAuthenticationConverter jwtAuthenticationConverter,
            CustomOidcUserService customOidcUserService,
            RefreshTokenService refreshTokenService,
            RefreshTokenCookieService refreshTokenCookieService,
            RateLimitingFilter rateLimitingFilter,
            @Value("${app.frontend-url}") String frontendUrl,
            AdminAccessChecker adminAccessChecker) {

        httpSecurity.addFilterBefore(rateLimitingFilter, UsernamePasswordAuthenticationFilter.class)
                .cors(cors -> cors.configurationSource(corsConfigurationSource(frontendUrl)))
                .csrf(csrf -> csrf
                        .csrfTokenRepository(CookieCsrfTokenRepository.withHttpOnlyFalse())
                        .csrfTokenRequestHandler(new CsrfTokenRequestAttributeHandler()))

                .authorizeHttpRequests(auth ->
                        auth.requestMatchers(
                                "/api/users/register",
                                "/api/users/token",
                                "/auth/login",
                                "/auth/refresh",
                                "/auth/logout",
                                "/oauth2/authorization/**",
                                "/login/oauth2/code/**",
                                "/error",
                                "/forgotpassword/**",
                                "/api/cart/**",
                                "/api/countries",
                                "/api/support/contact"
                        ).permitAll()
                        .requestMatchers(
                                org.springframework.http.HttpMethod.POST,
                                "/api/orders",
                                "/api/payments/intent"
                        ).permitAll()
                        .requestMatchers(
                                org.springframework.http.HttpMethod.GET,
                                "/api/categories/**",
                                "/api/products/**",
                                "/api/product-images/**",
                                "/api/attributes/**",
                                "/api/brands/**",
                                "/api/delivery-options/**"
                        ).permitAll()
                        .requestMatchers("/api/admin/**").access((authentication, context) -> {
                                org.springframework.security.core.Authentication currentAuthentication = authentication.get();
                                if (currentAuthentication == null
                                        || !currentAuthentication.isAuthenticated()
                                        || currentAuthentication instanceof org.springframework.security.authentication.AnonymousAuthenticationToken) {
                                        return new AuthorizationDecision(false);
                                }

                                if (!currentAuthentication.getAuthorities().stream()
                                        .anyMatch(grantedAuthority -> "ROLE_ADMIN".equals(grantedAuthority.getAuthority()))) {
                                    return new AuthorizationDecision(false);
                                }

                                if (adminAccessChecker.requiresAdminTwoFactor(currentAuthentication)) {
                                    return new AuthorizationDecision(false);
                                }

                                return new AuthorizationDecision(true);
                        })
                        .requestMatchers(org.springframework.http.HttpMethod.POST, "/api/products").access((authentication, context) -> {
                                org.springframework.security.core.Authentication currentAuthentication = authentication.get();
                                if (currentAuthentication == null || !currentAuthentication.isAuthenticated()) {
                                    return new AuthorizationDecision(false);
                                }
                                return new AuthorizationDecision(currentAuthentication.getAuthorities().stream()
                                        .anyMatch(grantedAuthority -> "ROLE_ADMIN".equals(grantedAuthority.getAuthority()))
                                        && !adminAccessChecker.requiresAdminTwoFactor(currentAuthentication));
                        })
                        .requestMatchers("/2fa/login/verify").authenticated()
                        .anyRequest().access((authentication, context) -> {
                                org.springframework.security.core.Authentication currentAuthentication = authentication.get();
                                if (currentAuthentication == null
                                                || !currentAuthentication.isAuthenticated()
                                                || currentAuthentication instanceof org.springframework.security.authentication.AnonymousAuthenticationToken) {
                                        return new AuthorizationDecision(false);
                                }

                                Object principal = currentAuthentication.getPrincipal();
                                if (principal instanceof org.springframework.security.oauth2.jwt.Jwt jwt
                                                && Boolean.TRUE.equals(jwt.getClaim("twoFactorPending"))) {
                                        return new AuthorizationDecision(false);
                                }

                                return new AuthorizationDecision(true);
                        })
                )
                .oauth2Login(oauth -> 
                        oauth.userInfoEndpoint(userInfo -> 
                                userInfo.oidcUserService(customOidcUserService))
                                .failureHandler(new SimpleUrlAuthenticationFailureHandler(
                                        frontendUrl + "/login?oauthError=google"))
                                .successHandler((request, response, authentication) -> {
                                    refreshTokenCookieService.add(
                                            response,
                                            refreshTokenService.issue(authentication).rawToken());
                                    response.sendRedirect(frontendUrl + "/?auth=google");
                                })
                )
                .oauth2ResourceServer(oauth2 ->
                        oauth2.jwt(jwt ->
                                jwt.jwtAuthenticationConverter(
                                        jwtAuthenticationConverter
                                )
                        )
                )
                .exceptionHandling(exceptions -> exceptions
                        .authenticationEntryPoint(new HttpStatusEntryPoint(HttpStatus.UNAUTHORIZED))
                        .accessDeniedHandler(new HttpStatusAccessDeniedHandler(HttpStatus.FORBIDDEN)));

        return httpSecurity.build();
    }

    @Bean
        public CorsConfigurationSource corsConfigurationSource(@Value("${app.frontend-url}") String frontendUrl) {
        CorsConfiguration configuration = new CorsConfiguration();
                configuration.setAllowedOrigins(List.of(frontendUrl));
        configuration.setAllowedMethods(List.of("GET", "POST", "PUT", "DELETE", "OPTIONS"));
        configuration.setAllowedHeaders(List.of(
                "Authorization", "Content-Type", "X-Requested-With", "X-XSRF-TOKEN"));
        configuration.setAllowCredentials(true);

        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", configuration);
        return source;
    }

    @Bean
    public SecretKey jwtSecretKey(
        @Value("${jwt.secret}") String secret){
            byte[] decodedKey = Base64.getDecoder().decode(secret);

            return new SecretKeySpec(decodedKey, "HmacSHA256");
        }
    
    @Bean
    public AuthenticationManager authenticationManager(
            DaoAuthenticationProvider provider) {

        return new ProviderManager(provider);
    }

    @Bean
    public JwtAuthenticationConverter jwtAuthenticationConverter() {

        JwtGrantedAuthoritiesConverter authoritiesConverter =
                new JwtGrantedAuthoritiesConverter();

        authoritiesConverter.setAuthoritiesClaimName(
                "authorities"
        );

        authoritiesConverter.setAuthorityPrefix("");

        JwtAuthenticationConverter
                authenticationConverter =
                new JwtAuthenticationConverter();

        authenticationConverter
                .setJwtGrantedAuthoritiesConverter(
                        authoritiesConverter
                );

        return authenticationConverter;
    }

     @Bean
    public JwtEncoder jwtEncoder(
            SecretKey secretKey) {

        return NimbusJwtEncoder
                .withSecretKey(secretKey)
                .algorithm(MacAlgorithm.HS256)
                .build();
    }

    @Bean
    public JwtDecoder jwtDecoder(
            SecretKey secretKey,
            @Value("${jwt.issuer}") String issuer,
            RevokedAccessTokenRepository revokedAccessTokenRepository) {

        NimbusJwtDecoder decoder =
                NimbusJwtDecoder
                        .withSecretKey(secretKey)
                        .macAlgorithm(MacAlgorithm.HS256)
                        .build();

        OAuth2TokenValidator<org.springframework.security.oauth2.jwt.Jwt> issuerValidator =
                JwtValidators.createDefaultWithIssuer(issuer);
        OAuth2TokenValidator<org.springframework.security.oauth2.jwt.Jwt> revocationValidator = jwt -> {
            String tokenId = jwt.getClaimAsString("jti");
            if (tokenId != null && revokedAccessTokenRepository.existsByTokenIdAndExpiresAtAfter(
                    tokenId, java.time.Instant.now())) {
                return OAuth2TokenValidatorResult.failure(
                        new org.springframework.security.oauth2.core.OAuth2Error(
                                "revoked_token", "Access token has been revoked.", null));
            }
            return OAuth2TokenValidatorResult.success();
        };
        decoder.setJwtValidator(new org.springframework.security.oauth2.core.DelegatingOAuth2TokenValidator<>(
                issuerValidator, revocationValidator));

        return decoder;
    }
    
}
