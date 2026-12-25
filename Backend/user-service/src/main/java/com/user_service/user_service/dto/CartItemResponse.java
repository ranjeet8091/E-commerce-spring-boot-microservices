package com.user_service.user_service.dto;

import java.time.LocalDateTime;

public record CartItemResponse(
        Long productId,
        Integer quantity,
        LocalDateTime updatedAt
) {}
