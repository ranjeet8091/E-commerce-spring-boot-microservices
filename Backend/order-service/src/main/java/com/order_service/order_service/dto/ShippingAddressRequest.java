package com.order_service.order_service.dto;

import jakarta.validation.constraints.NotBlank;

public record ShippingAddressRequest(
        @NotBlank String fullName,
        String phone,
        @NotBlank String label,
        @NotBlank String street,
        @NotBlank String city,
        @NotBlank String state,
        @NotBlank String pincode,
        @NotBlank String country
) {}
