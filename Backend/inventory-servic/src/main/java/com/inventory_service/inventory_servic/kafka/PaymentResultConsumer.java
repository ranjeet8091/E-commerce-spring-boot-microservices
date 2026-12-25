package com.inventory_service.inventory_servic.kafka;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.inventory_service.inventory_servic.dto.PaymentResultEvent;
import com.inventory_service.inventory_servic.service.InventoryService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@Slf4j
public class PaymentResultConsumer {

    private final InventoryService inventoryService;
    private final ObjectMapper objectMapper = new ObjectMapper();

    @KafkaListener(topics = "${app.kafka.topic.payment-events}", groupId = "${spring.kafka.consumer.group-id}")
    public void handlePaymentResult(String message) {
        try {
            PaymentResultEvent event = objectMapper.readValue(message, PaymentResultEvent.class);
            if ("PAYMENT_FAILED".equals(event.eventType())) {
                inventoryService.releaseForPaymentFailure(event);
            }
        } catch (JsonProcessingException exception) {
            log.error("Could not deserialize payment result event", exception);
            throw new IllegalArgumentException("Invalid payment result event", exception);
        }
    }
}
