package com.backend.dto;

import java.time.LocalDateTime;
import java.util.List;

import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public class User2FAActivationDto {
    private boolean enabled;
    private LocalDateTime enabledAt;
    private List<String> recoveryCodes;
}
