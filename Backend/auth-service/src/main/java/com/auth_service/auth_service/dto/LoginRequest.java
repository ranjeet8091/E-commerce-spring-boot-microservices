package com.auth_service.auth_service.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class LoginRequest {

    @NotBlank(message = "Email or phone is required")
    private String identifier; // User email ya phone number bhej sakta hai

    @NotBlank(message = "Password is required")
    private String password;
}
