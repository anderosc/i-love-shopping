package com.backend.dto;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class UserProfileUpdateDto {
    private String email;
    private String firstName;
    private String lastName;
    private String phoneNumber;
}
