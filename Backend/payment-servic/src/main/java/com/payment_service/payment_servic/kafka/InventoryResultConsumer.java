package com.payment_service.payment_servic.kafka;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.payment_service.payment_servic.dto.InventoryResultEvent;
import com.payment_service.payment_servic.service.PaymentService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@Slf4j
public class InventoryResultConsumer {

    private final PaymentService paymentService;
    private final ObjectMapper objectMapper = new ObjectMapper().registerModule(new JavaTimeModule());

    @KafkaListener(topics = "${app.kafka.topic.inventory-events}", groupId = "${spring.kafka.consumer.group-id}")
    public void handleInventoryResult(String message) {
        try {
            InventoryResultEvent event = objectMapper.readValue(message, InventoryResultEvent.class);
            paymentService.handleInventoryResult(event);
        } catch (JsonProcessingException exception) {
            log.error("Could not deserialize inventory result event", exception);
            throw new IllegalArgumentException("Invalid inventory result event", exception);
        }
    }
}
