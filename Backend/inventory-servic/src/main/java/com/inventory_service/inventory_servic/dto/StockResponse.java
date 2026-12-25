package com.inventory_service.inventory_servic.dto;

import java.time.LocalDateTime;

public record StockResponse(Long productId, Integer quantity, LocalDateTime updatedAt) {}
