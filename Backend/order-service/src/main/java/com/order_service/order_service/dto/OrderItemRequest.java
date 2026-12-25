
package com.order_service.order_service.dto;

import jakarta.validation.constraints.*;

public record OrderItemRequest(

        @NotNull
        @Positive
        Long productId,

        @NotNull
        @Min(1)
        @Max(100)
        Integer quantity

) {}
