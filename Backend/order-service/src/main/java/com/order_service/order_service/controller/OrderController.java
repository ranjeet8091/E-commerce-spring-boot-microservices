package com.order_service.order_service.controller;

import com.order_service.order_service.dto.CreateOrderRequest;
import com.order_service.order_service.dto.OrderResponse;
import com.order_service.order_service.dto.ShippingAddressRequest;
import com.order_service.order_service.service.OrderService;
import io.swagger.v3.oas.annotations.Parameter;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("/api/orders")
@RequiredArgsConstructor
@Validated
public class OrderController {

    private final OrderService orderService;

    @PostMapping
    public ResponseEntity<OrderResponse> createOrder(
            @Parameter(hidden = true) @Positive @RequestHeader("X-User-Id") Long userId,
            @Valid @RequestBody CreateOrderRequest request) {
        OrderResponse order = orderService.createOrder(userId, request);
        return ResponseEntity.created(URI.create("/api/orders/" + order.id())).body(order);
    }

    @GetMapping
    public ResponseEntity<List<OrderResponse>> getOrders(
            @Parameter(hidden = true) @Positive @RequestHeader("X-User-Id") Long userId) {
        return ResponseEntity.ok(orderService.getOrders(userId));
    }

    @GetMapping("/{orderId}")
    public ResponseEntity<OrderResponse> getOrder(
            @Parameter(hidden = true) @Positive @RequestHeader("X-User-Id") Long userId,
            @Positive @PathVariable Long orderId) {
        return ResponseEntity.ok(orderService.getOrder(userId, orderId));
    }

    @PutMapping("/{orderId}/shipping-address")
    public ResponseEntity<OrderResponse> updateShippingAddress(
            @Parameter(hidden = true) @Positive @RequestHeader("X-User-Id") Long userId,
            @Positive @PathVariable Long orderId,
            @Valid @RequestBody ShippingAddressRequest request) {
        return ResponseEntity.ok(orderService.updateShippingAddress(userId, orderId, request));
    }
}
