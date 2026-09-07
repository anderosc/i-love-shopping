package com.backend.controller;

import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.backend.dto.UserRegisterRequestDto;
import com.backend.dto.UserRegisterResponseDto;
import com.backend.dto.UserProfileDto;
import com.backend.dto.UserProfileUpdateDto;
import com.backend.entity.User;
import com.backend.service.auth.AuthService;
import com.backend.service.auth.UserRegisterException;
import com.backend.repository.UserRepository;

import java.util.Map;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.core.oidc.user.OidcUser;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import jakarta.validation.Valid;



@RestController
@RequestMapping("/api/users")
public class UserController {


    private AuthService authService;
    private UserRepository userRepository;

    public UserController(AuthService authService, UserRepository userRepository){
        this.authService = authService;
        this.userRepository = userRepository;
    }
    @GetMapping("/hello")
    public UserProfileDto getProfile(Authentication authentication) {
        return UserProfileDto.fromUser(findAuthenticatedUser(authentication));
    }

    @PutMapping("/hello")
    public UserProfileDto updateProfile(
            Authentication authentication,
            @RequestBody UserProfileUpdateDto profileUpdate) {
        User user = findAuthenticatedUser(authentication);
        user.setEmail(profileUpdate.getEmail());
        user.setFirstName(profileUpdate.getFirstName());
        user.setLastName(profileUpdate.getLastName());
        user.setPhoneNumber(profileUpdate.getPhoneNumber());
        return UserProfileDto.fromUser(userRepository.save(user));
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

   @PostMapping("/register")
    public ResponseEntity<?> register(
            @Valid @RequestBody UserRegisterRequestDto registerRequestDto) {
        UserRegisterResponseDto userRegisterResponseDto
                = authService.register(registerRequestDto);

        return ResponseEntity.ok(userRegisterResponseDto);
    }

    @ExceptionHandler(UserRegisterException.class)
    public ResponseEntity<Map<String, String>> handlePasswordMismatch(UserRegisterException exception) {
        return ResponseEntity.badRequest()
                .body(Map.of("error", exception.getMessage()));
    }


    @GetMapping("/token")
    public CsrfToken getToken(CsrfToken csrfToken) {
        return csrfToken;
    }

}
