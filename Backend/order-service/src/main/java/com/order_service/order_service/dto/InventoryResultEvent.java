package com.order_service.order_service.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

@JsonIgnoreProperties(ignoreUnknown = true)
public record InventoryResultEvent(
        String eventType,
        Long orderId,
        String orderNumber,
        boolean reserved,
        String message
) {}
