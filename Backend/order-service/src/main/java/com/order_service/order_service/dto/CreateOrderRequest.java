
package com.order_service.order_service.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;

import java.util.List;

public record CreateOrderRequest(

        @NotEmpty(message = "Order must contain at least one product")
        @Size(max = 50, message = "Maximum 50 products allowed")
        List<@Valid OrderItemRequest> items,

        @Valid ShippingAddressRequest shippingAddress
) {}
