package com.order_service.order_service.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

@JsonIgnoreProperties(ignoreUnknown = true)
public record PaymentResultEvent(
        String eventType,
        Long orderId,
        String orderNumber,
        String status,
        String message
) {}
