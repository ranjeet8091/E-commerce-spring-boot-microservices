package com.inventory_service.inventory_servic.dto;

import java.math.BigDecimal;
import java.util.List;

public record InventoryResultEvent(
        String eventType,
        Long orderId,
        String orderNumber,
        String userId,
        List<Item> items,
        BigDecimal totalAmount,
        boolean reserved,
        String message
) {
    public record Item(Long productId, Integer quantity) {}
}
