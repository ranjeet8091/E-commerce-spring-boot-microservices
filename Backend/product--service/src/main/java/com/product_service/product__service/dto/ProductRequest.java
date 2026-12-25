package com.product_service.product__service.dto;

import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

public record ProductRequest(
        @NotBlank(message = "Product name is required")
        @Size(max = 150, message = "Product name must not exceed 150 characters")
        String name,

        @NotBlank(message = "Product description is required")
        @Size(max = 4000, message = "Product description must not exceed 4000 characters")
        String description,

        @NotNull(message = "Product price is required")
        @DecimalMin(value = "0.00", message = "Product price cannot be negative")
        @Digits(integer = 10, fraction = 2, message = "Price must have up to 10 integer digits and 2 decimal places")
        BigDecimal price,

        @NotBlank(message = "Product category is required")
        @Size(max = 100, message = "Product category must not exceed 100 characters")
        String category,

        @Size(max = 2048, message = "Image URL must not exceed 2048 characters")
        String imageUrl
) {}
