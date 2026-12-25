package com.user_service.user_service.controller;

import com.user_service.user_service.dto.AddressRequest;
import com.user_service.user_service.dto.UpdateProfileRequest;
import com.user_service.user_service.entity.Address;
import com.user_service.user_service.entity.UserProfile;
import com.user_service.user_service.service.UserService;
import jakarta.validation.Valid;
import io.swagger.v3.oas.annotations.Parameter;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/users")
@RequiredArgsConstructor
public class UserController {

    private final UserService userService;

    @GetMapping("/me")
    public ResponseEntity<UserProfile> getMyProfile(
            @Parameter(hidden = true) @RequestHeader("X-User-Id") Long userId) {
        return ResponseEntity.ok(userService.getProfileById(userId));
    }

    @PutMapping("/me")
    public ResponseEntity<UserProfile> updateMyProfile(
            @Parameter(hidden = true) @RequestHeader("X-User-Id") Long userId,
            @Valid @RequestBody UpdateProfileRequest request) {
        return ResponseEntity.ok(userService.updateProfile(userId, request));
    }

    @PostMapping("/addresses")
    public ResponseEntity<Address> addAddress(
            @Parameter(hidden = true) @RequestHeader("X-User-Id") Long userId,
            @Valid @RequestBody AddressRequest request) {
        return ResponseEntity.ok(userService.addAddress(userId, request));
    }

    @PutMapping("/addresses/{addressId}")
    public ResponseEntity<Address> updateAddress(
            @Parameter(hidden = true) @RequestHeader("X-User-Id") Long userId,
            @PathVariable Long addressId,
            @Valid @RequestBody AddressRequest request) {
        return ResponseEntity.ok(userService.updateAddress(userId, addressId, request));
    }

    @GetMapping("/addresses")
    public ResponseEntity<List<Address>> getAddresses(
            @Parameter(hidden = true) @RequestHeader("X-User-Id") Long userId) {
        return ResponseEntity.ok(userService.getUserAddresses(userId));
    }

    @DeleteMapping("/addresses/{addressId}")
    public ResponseEntity<Map<String, String>> deleteAddress(
            @Parameter(hidden = true) @RequestHeader("X-User-Id") Long userId,
            @PathVariable Long addressId) {
        String message = userService.deleteAddress(userId, addressId);
        return ResponseEntity.ok(Map.of("message", message));
    }

    @GetMapping("/{userId}")
    public ResponseEntity<UserProfile> getUserById(@PathVariable Long userId) {
        return ResponseEntity.ok(userService.getProfileById(userId));
    }
}