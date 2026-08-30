package com.backend.service;

import com.backend.entity.Users;

import java.util.Optional;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import com.backend.dto.UserRegisterRequestDto;
import com.backend.repository.UserRepository;

@Service
public class AuthService {
    
    private UserRepository userRepository;
    private PasswordEncoder passwordEncoder = new BCryptPasswordEncoder();

    public AuthService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    public UserRegisterRequestDto register(UserRegisterRequestDto registerRequestDto){
        Users user = new Users();
        user.setEmail(registerRequestDto.getEmail());
        

        String encodedPassword = passwordEncoder.encode(registerRequestDto.getPassword());

        user.setPassword(encodedPassword);
        user.setEnabled(true);

        userRepository.save(user);

        UserRegisterRequestDto responseDto = new UserRegisterRequestDto();

        responseDto.setEmail(user.getEmail());
        responseDto.setMessage("User saved successfully!");

        return responseDto;
    }

}
