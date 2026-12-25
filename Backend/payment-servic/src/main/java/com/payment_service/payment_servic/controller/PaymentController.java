package com.payment_service.payment_servic.controller;

import com.payment_service.payment_servic.dto.PaymentResponse;
import com.payment_service.payment_servic.service.PaymentService;
import io.swagger.v3.oas.annotations.Parameter;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/payments")
@RequiredArgsConstructor
public class PaymentController {

    private final PaymentService paymentService;

    @GetMapping
    public ResponseEntity<List<PaymentResponse>> getMyPayments(
            @Parameter(hidden = true) @RequestHeader("X-User-Id") Long userId) {
        return ResponseEntity.ok(paymentService.getMyPayments(userId));
    }

    @GetMapping("/{orderId}")
    public ResponseEntity<PaymentResponse> getMyPayment(
            @Parameter(hidden = true) @RequestHeader("X-User-Id") Long userId,
            @PathVariable Long orderId) {
        return ResponseEntity.ok(paymentService.getMyPayment(userId, orderId));
    }

    @PostMapping("/{orderId}/success")
    public ResponseEntity<PaymentResponse> simulateSuccess(
            @Parameter(hidden = true) @RequestHeader("X-User-Id") Long userId,
            @PathVariable Long orderId) {
        return ResponseEntity.ok(paymentService.completePayment(userId, orderId, true));
    }

    @PostMapping("/{orderId}/failure")
    public ResponseEntity<PaymentResponse> simulateFailure(
            @Parameter(hidden = true) @RequestHeader("X-User-Id") Long userId,
            @PathVariable Long orderId) {
        return ResponseEntity.ok(paymentService.completePayment(userId, orderId, false));
    }
}
