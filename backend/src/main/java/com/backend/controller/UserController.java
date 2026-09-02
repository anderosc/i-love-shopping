package com.backend.controller;

import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.backend.dto.UserRegisterRequestDto;
import com.backend.dto.UserRegisterResponseDto;
import com.backend.entity.User;
import com.backend.service.AuthService;
import com.backend.repository.UserRepository;

import java.util.HashMap;
import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.core.oidc.user.OidcUser;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;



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
    public String sayHello(Authentication authentication) {
        User user;

        if (authentication.getPrincipal() instanceof OidcUser oidcUser) {
            user = userRepository
                    .findByProviderAndProviderSubject("google", oidcUser.getSubject())
                    .orElseThrow();
        } else {
            user = userRepository.findByEmail(authentication.getName()).orElseThrow();
        }

        return "Hello, " + user.getFirstName();
    }

   @PostMapping("/register")
    public ResponseEntity<UserRegisterResponseDto> register(
            @RequestBody UserRegisterRequestDto registerRequestDto) {
        UserRegisterResponseDto userRegisterResponseDto
                = authService.register(registerRequestDto);

        return ResponseEntity.ok(userRegisterResponseDto);
    }


    @GetMapping("/token")
    public CsrfToken getToken(CsrfToken csrfToken) {
        return csrfToken;
    }

    @GetMapping("/profile")
    public Map<String, Object> profile(@AuthenticationPrincipal OidcUser oidcUser) {
       User user = authService.findByProviderAndSubject("google", oidcUser.getSubject())
       .orElseThrow();

       Map<String, Object> response = new HashMap<>();

       response.put("internalUserId", user.getId());
       response.put("provider", user.getProvider());
       response.put("subject", user.getProviderSubject());
       response.put("firstName", user.getFirstName());
       response.put("email", user.getEmail());
    
       return response;

    }
    
    
}


