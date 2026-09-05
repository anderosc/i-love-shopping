package com.backend.dto;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class User2FAVerifyRequestDto {
    private String code;
}
