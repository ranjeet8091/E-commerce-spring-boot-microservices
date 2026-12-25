package com.notification_service.notification_servic.dto;

import java.time.LocalDateTime;

public record NotificationResponse(
        Long id,
        Long orderId,
        String eventType,
        String title,
        String message,
        boolean read,
        LocalDateTime createdAt
) {}
