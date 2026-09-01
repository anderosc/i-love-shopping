package com.backend.service;

import com.backend.entity.UserRole;
import com.backend.entity.Users;

import java.util.Optional;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import com.backend.dto.UserRegisterRequestDto;
import com.backend.dto.UserRegisterResponseDto;
import com.backend.repository.UserRepository;
import com.backend.repository.RoleRepository;


@Service
public class AuthService {
    
    private UserRepository userRepository;
    private PasswordEncoder passwordEncoder = new BCryptPasswordEncoder();
    private RoleRepository roleRepository;

    public AuthService(UserRepository userRepository, RoleRepository roleRepository, PasswordEncoder passwordEncoder ) {
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.passwordEncoder = passwordEncoder;
    }

    public UserRegisterResponseDto register(UserRegisterRequestDto registerRequestDto){
        Users user = new Users();
        user.setEmail(registerRequestDto.getEmail());
        

        String encodedPassword = passwordEncoder.encode(registerRequestDto.getPassword());

        user.setPassword(encodedPassword);
        user.setEnabled(true);

        UserRole role = roleRepository.findByName("ROLE_USER").get();
        user.getRoles().add(role);

        userRepository.save(user);

        UserRegisterResponseDto responseDto = new UserRegisterResponseDto();

        responseDto.setEmail(user.getEmail());
        responseDto.setMessage("User saved successfully!");

        return responseDto;
    }

}
