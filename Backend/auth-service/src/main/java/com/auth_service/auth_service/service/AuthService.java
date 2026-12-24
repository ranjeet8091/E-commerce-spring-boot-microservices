package com.auth_service.auth_service.service;


import com.auth_service.auth_service.dto.*;
import com.auth_service.auth_service.entity.Role;
import com.auth_service.auth_service.entity.User;
import com.auth_service.auth_service.kafka.UserEventProducer;
import com.auth_service.auth_service.repository.UserRepository;
import com.auth_service.auth_service.security.JwtUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtUtil jwtUtil;
    private final UserEventProducer userEventProducer;
    private final StringRedisTemplate redisTemplate;


    @Transactional
    public AuthResponse register(RegisterRequest request) {
        if (userRepository.existsByEmail(request.getEmail())) {
            throw new RuntimeException("Email already registered: " + request.getEmail());
        }
        if (userRepository.existsByPhone(request.getPhone())) {
            throw new RuntimeException("Phone number already registered: " + request.getPhone());
        }

        Role assignedRole = (request.getRole() != null && request.getRole().equalsIgnoreCase("ADMIN"))
                ? Role.ROLE_ADMIN
                : Role.ROLE_USER;

        User user = User.builder()
                .email(request.getEmail())
                .phone(request.getPhone())
                .password(passwordEncoder.encode(request.getPassword()))
                .role(assignedRole)
                .enabled(true)
                .build();

        User savedUser = userRepository.save(user);

        // Publish USER_REGISTERED event (user-service isi se profile create karegi)
        userEventProducer.publishUserRegistered(
                UserRegisteredEvent.builder()
                        .userId(savedUser.getId())
                        .fullName(request.getFullName())
                        .email(savedUser.getEmail())
                        .phone(savedUser.getPhone())
                        .role(savedUser.getRole().name())
                        .build()
        );

        String token = jwtUtil.generateToken(savedUser.getId(), savedUser.getEmail(), savedUser.getRole().name());

        return AuthResponse.builder()
                .token(token)
                .userId(savedUser.getId())
                .email(savedUser.getEmail())
                .phone(savedUser.getPhone())
                .role(savedUser.getRole().name())
                .message("User registered successfully")
                .build();
    }

    public AuthResponse login(LoginRequest request) {
        User user = userRepository.findByEmailOrPhone(request.getIdentifier(), request.getIdentifier())
                .orElseThrow(() -> new RuntimeException("Invalid email/phone or password"));

        if (!Boolean.TRUE.equals(user.getEnabled())) {
            throw new RuntimeException("Account is disabled. Contact support.");
        }

        if (!passwordEncoder.matches(request.getPassword(), user.getPassword())) {
            throw new RuntimeException("Invalid email/phone or password");
        }

        String token = jwtUtil.generateToken(user.getId(), user.getEmail(), user.getRole().name());

        return AuthResponse.builder()
                .token(token)
                .userId(user.getId())
                .email(user.getEmail())
                .phone(user.getPhone())
                .role(user.getRole().name())
                .message("Login successful")
                .build();
    }

    public String logout(String authHeader) {
        if (authHeader != null && authHeader.startsWith("Bearer ")) {
            String token = authHeader.substring(7);
            long remainingMillis = jwtUtil.getRemainingExpiration(token);
            if (remainingMillis > 0) {
                redisTemplate.opsForValue().set("auth:blacklist:" + token, "true", Duration.ofMillis(remainingMillis));
            }
        }
        return "Logged out successfully";
    }

    public String updateUserStatus(Long userId, boolean enabled) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new RuntimeException("User not found with id: " + userId));
        user.setEnabled(enabled);
        userRepository.save(user);
        return "User " + userId + " enabled status set to: " + enabled;
    }
}