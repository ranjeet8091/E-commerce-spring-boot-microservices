package com.payment_service.payment_servic.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.payment_service.payment_servic.dto.InventoryResultEvent;
import com.payment_service.payment_servic.dto.PaymentResponse;
import com.payment_service.payment_servic.dto.PaymentResultEvent;
import com.payment_service.payment_servic.entity.Payment;
import com.payment_service.payment_servic.repository.PaymentRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.kafka.common.KafkaException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.concurrent.TimeUnit;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeoutException;

@Service
@RequiredArgsConstructor
@Slf4j
public class PaymentService {

    private final PaymentRepository paymentRepository;
    private final KafkaTemplate<String, Object> kafkaTemplate;

    @Value("${app.kafka.topic.payment-events}")
    private String paymentEventsTopic;

    private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper().registerModule(new JavaTimeModule());

    @Transactional
    public void handleInventoryResult(InventoryResultEvent event) {
        if (!event.reserved()) {
            log.info("Skipping payment for order {} because inventory was not reserved", event.orderNumber());
            return;
        }

        paymentRepository.findByOrderId(event.orderId())
                .orElseGet(() -> paymentRepository.save(Payment.builder()
                        .orderId(event.orderId())
                        .orderNumber(event.orderNumber())
                        .userId(event.userId())
                        .amount(event.totalAmount())
                        .status("PENDING")
                        .provider("SANDBOX")
                        .message("Choose sandbox success or failure to complete this payment")
                        .itemsJson(writeItems(event.items()))
                        .build()));
        log.info("Sandbox payment is ready for order {}", event.orderNumber());
    }

    @Transactional
    public PaymentResponse completePayment(Long userId, Long orderId, boolean successful) {
        Payment payment = paymentRepository.findByOrderId(orderId)
                .filter(existing -> existing.getUserId().equals(String.valueOf(userId)))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "Payment not found for order id: " + orderId));

        if (!"PENDING".equals(payment.getStatus())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Payment is already " + payment.getStatus().toLowerCase());
        }

        payment.setStatus(successful ? "SUCCESS" : "FAILED");
        payment.setMessage(successful
                ? "Sandbox payment approved; no real charge was made"
                : "Sandbox payment declined; no real charge was made");
        paymentRepository.saveAndFlush(payment);

        PaymentResultEvent result = new PaymentResultEvent(
                successful ? "PAYMENT_SUCCEEDED" : "PAYMENT_FAILED",
                payment.getId(),
                payment.getOrderId(),
                payment.getOrderNumber(),
                payment.getUserId(),
                payment.getAmount(),
                payment.getStatus(),
                payment.getMessage(),
                payment.getCreatedAt(),
                readItems(payment.getItemsJson()));
        publishPaymentResult(payment, result);
        return toResponse(payment);
    }

    @Transactional(readOnly = true)
    public java.util.List<PaymentResponse> getMyPayments(Long userId) {
        return paymentRepository.findByUserIdOrderByCreatedAtDesc(String.valueOf(userId))
                .stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public PaymentResponse getMyPayment(Long userId, Long orderId) {
        Payment payment = paymentRepository.findByOrderId(orderId)
                .filter(existing -> existing.getUserId().equals(String.valueOf(userId)))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "Payment not found for order id: " + orderId));
        return toResponse(payment);
    }

    private String writeItems(java.util.List<InventoryResultEvent.Item> items) {
        try {
            return OBJECT_MAPPER.writeValueAsString(items);
        } catch (JsonProcessingException exception) {
            throw new IllegalStateException("Could not save sandbox payment items", exception);
        }
    }

    private java.util.List<PaymentResultEvent.Item> readItems(String itemsJson) {
        if (itemsJson == null || itemsJson.isBlank()) {
            return java.util.List.of();
        }
        try {
            return OBJECT_MAPPER.readValue(itemsJson, new TypeReference<>() {});
        } catch (JsonProcessingException exception) {
            throw new IllegalStateException("Could not read sandbox payment items", exception);
        }
    }

    private void publishPaymentResult(Payment payment, PaymentResultEvent event) {
        try {
            kafkaTemplate.send(paymentEventsTopic, payment.getOrderNumber(), event)
                    .get(10, TimeUnit.SECONDS);
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                    "Payment result publishing was interrupted", exception);
        } catch (ExecutionException | TimeoutException | KafkaException exception) {
            log.error("Failed to publish payment result for order {}", payment.getOrderNumber(), exception);
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                    "Could not publish payment result; retry the sandbox action", exception);
        }
    }

    private PaymentResponse toResponse(Payment payment) {
        return new PaymentResponse(
                payment.getId(),
                payment.getOrderId(),
                payment.getOrderNumber(),
                payment.getUserId(),
                payment.getAmount(),
                payment.getStatus(),
                payment.getProvider(),
                payment.getMessage(),
                payment.getCreatedAt());
    }
}
