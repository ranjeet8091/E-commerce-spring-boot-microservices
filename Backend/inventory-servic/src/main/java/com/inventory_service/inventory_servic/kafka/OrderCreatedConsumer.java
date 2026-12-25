package com.inventory_service.inventory_servic.kafka;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.inventory_service.inventory_servic.dto.OrderCreatedEvent;
import com.inventory_service.inventory_servic.service.InventoryService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@Slf4j
public class OrderCreatedConsumer {

    private final InventoryService inventoryService;
    private final ObjectMapper objectMapper = new ObjectMapper();

    @KafkaListener(topics = "${app.kafka.topic.order-events}", groupId = "${spring.kafka.consumer.group-id}")
    public void handleOrderCreated(String message) {
        try {
            OrderCreatedEvent event = objectMapper.readValue(message, OrderCreatedEvent.class);
            if ("ORDER_CREATED".equals(event.eventType())) {
                inventoryService.reserveForOrder(event);
            }
        } catch (JsonProcessingException exception) {
            log.error("Could not deserialize order-created event", exception);
            throw new IllegalArgumentException("Invalid order-created event", exception);
        }
    }
}
