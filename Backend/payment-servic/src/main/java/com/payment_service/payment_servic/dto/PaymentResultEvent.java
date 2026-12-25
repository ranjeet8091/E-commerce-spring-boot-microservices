package com.payment_service.payment_servic.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public record PaymentResultEvent(
        String eventType,
        Long paymentId,
        Long orderId,
        String orderNumber,
        String userId,
        BigDecimal amount,
        String status,
        String message,
        LocalDateTime createdAt,
        List<Item> items
) {
    public record Item(Long productId, Integer quantity) {}
}
