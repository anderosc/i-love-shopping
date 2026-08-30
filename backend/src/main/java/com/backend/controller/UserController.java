package com.backend.controller;

import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.backend.dto.UserRegisterRequestDto;
import com.backend.service.AuthService;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;



@RestController
@RequestMapping("/api/users")
public class UserController {


    private AuthService authService;

    public UserController(AuthService authService){
        this.authService = authService;
    }
    @GetMapping("/hello")
    public String sayHello() {
                System.out.println(">>> USER CONTROLLER HIT <<<");
        return "Hello, User!";
    }

    @PostMapping("/register")
    public ResponseEntity<UserRegisterRequestDto> register(@RequestBody UserRegisterRequestDto userRegisterRequestDto) {
        UserRegisterRequestDto user = authService.register(userRegisterRequestDto);
        // Implementation for user registration
        return ResponseEntity.ok(userRegisterRequestDto);
    }


    @GetMapping("/token")
    public CsrfToken getToken(CsrfToken csrfToken) {
        return csrfToken;
    }
    
}
