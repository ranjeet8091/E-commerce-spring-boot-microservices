package com.order_service.order_service.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public record OrderCreatedEvent(
        String eventType,
        Long orderId,
        String orderNumber,
        String userId,
        List<Item> items,
        BigDecimal totalAmount,
        LocalDateTime createdAt
) {

    public record Item(
            Long productId,
            Integer quantity,
            BigDecimal unitPrice,
            BigDecimal subtotal
    ) {}
}
