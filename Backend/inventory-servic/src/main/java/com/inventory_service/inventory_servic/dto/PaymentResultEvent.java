package com.inventory_service.inventory_servic.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.util.List;

@JsonIgnoreProperties(ignoreUnknown = true)
public record PaymentResultEvent(
        String eventType,
        Long orderId,
        List<Item> items
) {
    public record Item(Long productId, Integer quantity) {}
}
