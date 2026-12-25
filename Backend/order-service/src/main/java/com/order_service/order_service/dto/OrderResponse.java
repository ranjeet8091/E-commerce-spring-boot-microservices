
package com.order_service.order_service.dto;

import com.order_service.order_service.enums.OrderStatus;
import com.order_service.order_service.entity.ShippingAddress;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public record OrderResponse(
        Long id,
        String orderNumber,
        String userId,
        List<ItemResponse> items,
        BigDecimal totalAmount,
        OrderStatus status,
        LocalDateTime createdAt,
        ShippingAddress shippingAddress
) {

    public record ItemResponse(
            Long productId,
            Integer quantity,
            BigDecimal unitPrice,
            BigDecimal subtotal
    ) {}
}
