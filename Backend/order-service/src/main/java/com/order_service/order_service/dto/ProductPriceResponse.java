package com.order_service.order_service.dto;

import java.math.BigDecimal;

public record ProductPriceResponse(
        Long id,
        BigDecimal price
) {}
