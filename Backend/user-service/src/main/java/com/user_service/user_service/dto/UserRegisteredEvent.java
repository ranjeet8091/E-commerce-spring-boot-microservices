package com.user_service.user_service.dto;

import lombok.*;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class UserRegisteredEvent {
    private Long userId;
    private String fullName;
    private String email;
    private String phone;
    private String role;
}