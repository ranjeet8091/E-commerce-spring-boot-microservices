package com.auth_service.auth_service.service;

import com.auth_service.auth_service.dto.*;
import com.auth_service.auth_service.entity.Role;
import com.auth_service.auth_service.entity.User;
import com.auth_service.auth_service.kafka.UserEventProducer;
import com.auth_service.auth_service.repository.UserRepository;
import com.auth_service.auth_service.security.JwtUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import com.auth_service.auth_service.exception.OtpEmailDeliveryException;
import org.springframework.mail.MailException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.time.Duration;

@Service
@Slf4j
@RequiredArgsConstructor
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtUtil jwtUtil;
    private final UserEventProducer userEventProducer;
    private final StringRedisTemplate redisTemplate;
    private final GoogleTokenVerifierService googleTokenVerifierService;
    private final JavaMailSender mailSender;

    @Value("${app.otp.expiry-minutes:5}")
    private long otpExpiryMinutes;

    @Value("${app.otp.cooldown-seconds:60}")
    private long otpCooldownSeconds;

    @Value("${app.otp.max-attempts:5}")
    private int otpMaxAttempts;

    @Value("${app.otp.log-code:false}")
    private boolean logOtpCode;

    @Value("${app.mail.enabled:false}")
    private boolean mailEnabled;

    @Value("${app.mail.from:}")
    private String mailFrom;

    @Value("${spring.mail.username:}")
    private String mailUsername;

    @Value("${spring.mail.password:}")
    private String mailPassword;

    // Helper: Same JWT + AuthResponse sabhi login methods ke liye
    private AuthResponse buildAuthResponse(User user, String message) {
        String token = jwtUtil.generateToken(user.getId(), user.getEmail(), user.getRole().name());
        return AuthResponse.builder()
                .token(token)
                .userId(user.getId())
                .email(user.getEmail())
                .phone(user.getPhone())
                .role(user.getRole().name())
                .message(message)
                .build();
    }

    // 1. OTP Send (with Redis Cooldown / Idempotency)
    public String sendLoginOtp(String rawEmail) {
        String email = rawEmail.trim().toLowerCase();
        userRepository.findByEmail(email)
                .orElseThrow(() -> new IllegalArgumentException("No account found with this email"));

        if (!mailEnabled && !logOtpCode) {
            throw new IllegalStateException("OTP email delivery is not configured.");
        }
        if (mailEnabled && (mailUsername.isBlank() || mailPassword.isBlank() || mailFrom.isBlank())) {
            throw new OtpEmailDeliveryException("OTP email delivery is not configured.", null);
        }

        String cooldownKey = "otp:cooldown:" + email;
        if (Boolean.TRUE.equals(redisTemplate.hasKey(cooldownKey))) {
            throw new IllegalStateException("Please wait " + otpCooldownSeconds + " seconds before requesting a new OTP");
        }

        String otp = String.format("%06d", new SecureRandom().nextInt(1_000_000));

        String otpKey = "otp:login:" + email;
        String attemptsKey = "otp:attempts:" + email;
        redisTemplate.opsForValue().set(otpKey, otp, Duration.ofMinutes(otpExpiryMinutes));
        redisTemplate.opsForValue().set(cooldownKey, "1", Duration.ofSeconds(otpCooldownSeconds));
        redisTemplate.delete(attemptsKey);

        if (mailEnabled) {
            SimpleMailMessage message = new SimpleMailMessage();
            message.setFrom(mailFrom);
            message.setTo(email);
            message.setSubject("Your login verification code");
            message.setText("Your login code is " + otp + ". It expires in "
                    + otpExpiryMinutes + " minutes. If you did not request this code, ignore this email.");
            try {
                mailSender.send(message);
            } catch (MailException ex) {
                redisTemplate.delete(otpKey);
                redisTemplate.delete(cooldownKey);
                redisTemplate.delete(attemptsKey);
                throw new OtpEmailDeliveryException("Could not send the login code. Please try again later.", ex);
            }
            return "OTP sent to your email.";
        }

        if (logOtpCode) {
            log.warn("Development OTP for {}: {}", email, otp);
            return "OTP generated. Check the auth-service logs for the development code.";
        }
        throw new IllegalStateException("OTP email delivery is not configured.");
    }

    // 2. OTP Verify & Login
    public AuthResponse verifyLoginOtp(String rawEmail, String otp) {
        String email = rawEmail.trim().toLowerCase();
        String otpKey = "otp:login:" + email;
        String attemptsKey = "otp:attempts:" + email;

        String savedOtp = redisTemplate.opsForValue().get(otpKey);
        if (savedOtp == null) {
            throw new IllegalArgumentException("OTP expired or not found");
        }

        if (!savedOtp.equals(otp)) {
            Long attempts = redisTemplate.opsForValue().increment(attemptsKey);
            if (attempts != null && attempts == 1L) {
                redisTemplate.expire(attemptsKey, Duration.ofMinutes(otpExpiryMinutes));
            }
            if (attempts != null && attempts >= otpMaxAttempts) {
                redisTemplate.delete(otpKey);
                redisTemplate.delete(attemptsKey);
                throw new IllegalArgumentException("Too many invalid attempts. Request a new OTP.");
            }
            throw new IllegalArgumentException("Invalid OTP");
        }

        // One-time use: verify hote hi delete
        redisTemplate.delete(otpKey);
        redisTemplate.delete(attemptsKey);

        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new IllegalArgumentException("User not found"));

        if (!Boolean.TRUE.equals(user.getEnabled())) {
            throw new IllegalStateException("Account is disabled. Contact support.");
        }

        return buildAuthResponse(user, "OTP login successful");
    }

    // 3. Google Login / Auto-Register
    @Transactional
    public AuthResponse loginWithGoogle(String idToken) {
        var payload = googleTokenVerifierService.verify(idToken);
        String email = payload.getEmail().trim().toLowerCase();
        String googleId = payload.getSubject();
        String fullName = payload.get("name") != null ? (String) payload.get("name") : email;

        User user = userRepository.findByEmail(email).orElseGet(() -> {
            User newUser = User.builder()
                    .email(email)
                    .password(null)
                    .authProvider("GOOGLE")
                    .providerId(googleId)
                    .role(Role.ROLE_USER)
                    .enabled(true)
                    .build();

            User savedUser = userRepository.save(newUser);

            // Same Kafka event taaki user-service profile create kar de
            userEventProducer.publishUserRegistered(
                    UserRegisteredEvent.builder()
                            .userId(savedUser.getId())
                            .fullName(fullName)
                            .email(savedUser.getEmail())
                            .phone(savedUser.getPhone())
                            .role(savedUser.getRole().name())
                            .build()
            );
            return savedUser;
        });

        if (!Boolean.TRUE.equals(user.getEnabled())) {
            throw new IllegalStateException("Account is disabled. Contact support.");
        }

        return buildAuthResponse(user, "Google login successful");
    }

    @Transactional
    public AuthResponse register(RegisterRequest request) {
        String email = request.getEmail().trim().toLowerCase();
        if (userRepository.existsByEmail(email)) {
            throw new RuntimeException("Email already registered: " + email);
        }
        if (userRepository.existsByPhone(request.getPhone())) {
            throw new RuntimeException("Phone number already registered: " + request.getPhone());
        }

        Role assignedRole = (request.getRole() != null && request.getRole().equalsIgnoreCase("ADMIN"))
                ? Role.ROLE_ADMIN
                : Role.ROLE_USER;

        User user = User.builder()
                .email(email)
                .phone(request.getPhone())
                .password(passwordEncoder.encode(request.getPassword()))
                .authProvider("LOCAL")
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

        return buildAuthResponse(savedUser, "User registered successfully");
    }

    public AuthResponse login(LoginRequest request) {
        String identifier = request.getIdentifier().trim();
        if (identifier.contains("@")) {
            identifier = identifier.toLowerCase();
        }
        User user = userRepository.findByEmailOrPhone(identifier, identifier)
                .orElseThrow(() -> new RuntimeException("Invalid email/phone or password"));

        if (!Boolean.TRUE.equals(user.getEnabled())) {
            throw new RuntimeException("Account is disabled. Contact support.");
        }

        if (user.getPassword() == null) {
            throw new RuntimeException("This account uses Google Sign-In. Please login with Google or OTP.");
        }

        if (!passwordEncoder.matches(request.getPassword(), user.getPassword())) {
            throw new RuntimeException("Invalid email/phone or password");
        }

        return buildAuthResponse(user, "Login successful");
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