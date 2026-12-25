package com.inventory_service.inventory_servic.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.math.BigDecimal;
import java.util.List;

@JsonIgnoreProperties(ignoreUnknown = true)
public record OrderCreatedEvent(
        String eventType,
        Long orderId,
        String orderNumber,
        String userId,
        List<Item> items,
        BigDecimal totalAmount
) {
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Item(Long productId, Integer quantity) {}
}
