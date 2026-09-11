package com.backend.utils;

import java.util.Optional;

import com.backend.entity.PasswordResetToken;

public record ChangePassword (String password, String repeatPassword, String resetToken){
    
}
