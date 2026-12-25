package com.notification_service.notification_servic.controller;

import com.notification_service.notification_servic.dto.NotificationResponse;
import com.notification_service.notification_servic.service.NotificationService;
import io.swagger.v3.oas.annotations.Parameter;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/notifications")
@RequiredArgsConstructor
public class NotificationController {

    private final NotificationService notificationService;

    @GetMapping
    public ResponseEntity<List<NotificationResponse>> getMyNotifications(
            @Parameter(hidden = true) @RequestHeader("X-User-Id") Long userId) {
        return ResponseEntity.ok(notificationService.getMyNotifications(userId));
    }

    @PatchMapping("/{notificationId}/read")
    public ResponseEntity<NotificationResponse> markRead(
            @Parameter(hidden = true) @RequestHeader("X-User-Id") Long userId,
            @PathVariable Long notificationId) {
        return ResponseEntity.ok(notificationService.markRead(userId, notificationId));
    }

    @DeleteMapping
    public ResponseEntity<Void> deleteMyNotifications(
            @Parameter(hidden = true) @RequestHeader("X-User-Id") Long userId) {
        notificationService.deleteMyNotifications(userId);
        return ResponseEntity.noContent().build();
    }
}
