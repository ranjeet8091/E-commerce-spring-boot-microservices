package com.payment_service.payment_servic.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record PaymentResponse(
        Long id,
        Long orderId,
        String orderNumber,
        String userId,
        BigDecimal amount,
        String status,
        String provider,
        String message,
        LocalDateTime createdAt
) {}
