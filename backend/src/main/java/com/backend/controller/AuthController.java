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


@RestController
@RequestMapping("/auth")
public class AuthController {

    @Autowired
    private AuthenticationManager authenticationManager;

     

    @Autowired
    private JwtService jwtService;

    @Autowired
    private UserRepository userRepository;

    private final ResourceLoader resourceLoader;

    public AuthController(ResourceLoader resourceLoader) {
        this.resourceLoader = resourceLoader;
    }
    
    @PostMapping("/login")
    public LoginResponseDto login(
            @RequestBody LoginRequestDto loginRequestDto) {

        Authentication authenticationRequest =
                UsernamePasswordAuthenticationToken.unauthenticated(
                        loginRequestDto.getEmail(),
                        loginRequestDto.getPassword()
                );

        Authentication authentication =
                authenticationManager.authenticate(authenticationRequest);

        User user = userRepository.findByEmail(authentication.getName()).orElseThrow();
        if (user.getUser2FA() != null && user.getUser2FA().isEnabled()) {
            String challengeToken = jwtService.generateTwoFactorChallenge(authentication);
            return new LoginResponseDto(null, true, challengeToken);
        }

        String token = jwtService.generateToken(authentication);

        return new LoginResponseDto(token, false, null);
    }

        @PostMapping("/logout")
        public ResponseEntity<Void> logout(
                        HttpServletRequest request,
                        HttpServletResponse response,
                        Authentication authentication) {
                new SecurityContextLogoutHandler().logout(request, response, authentication);
                return ResponseEntity.noContent().build();
        }
    
}
