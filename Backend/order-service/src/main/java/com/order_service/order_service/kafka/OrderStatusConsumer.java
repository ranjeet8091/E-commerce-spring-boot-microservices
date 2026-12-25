package com.order_service.order_service.kafka;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.order_service.order_service.dto.InventoryResultEvent;
import com.order_service.order_service.dto.PaymentResultEvent;
import com.order_service.order_service.entity.Order;
import com.order_service.order_service.enums.OrderStatus;
import com.order_service.order_service.repository.OrderRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
@Slf4j
public class OrderStatusConsumer {

    private final OrderRepository orderRepository;
    private final ObjectMapper objectMapper = new ObjectMapper();

    @KafkaListener(topics = "${app.kafka.topic.inventory-events}", groupId = "${spring.kafka.consumer.group-id}")
    @Transactional
    public void handleInventoryResult(String message) {
        try {
            InventoryResultEvent event = objectMapper.readValue(message, InventoryResultEvent.class);
            if ("INVENTORY_REJECTED".equals(event.eventType())) {
                updateStatus(event.orderId(), OrderStatus.CANCELLED, event.message());
            }
        } catch (JsonProcessingException exception) {
            log.error("Could not deserialize inventory result event", exception);
            throw new IllegalArgumentException("Invalid inventory result event", exception);
        }
    }

    @KafkaListener(topics = "${app.kafka.topic.payment-events}", groupId = "${spring.kafka.consumer.group-id}")
    @Transactional
    public void handlePaymentResult(String message) {
        try {
            PaymentResultEvent event = objectMapper.readValue(message, PaymentResultEvent.class);
            if ("PAYMENT_SUCCEEDED".equals(event.eventType())) {
                updateStatus(event.orderId(), OrderStatus.CONFIRMED, event.message());
            } else if ("PAYMENT_FAILED".equals(event.eventType())) {
                updateStatus(event.orderId(), OrderStatus.PAYMENT_FAILED, event.message());
            }
        } catch (JsonProcessingException exception) {
            log.error("Could not deserialize payment result event", exception);
            throw new IllegalArgumentException("Invalid payment result event", exception);
        }
    }

    private void updateStatus(Long orderId, OrderStatus status, String reason) {
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new IllegalStateException("Order not found for event, id=" + orderId));
        if (order.getStatus() != OrderStatus.PENDING) {
            log.info("Ignoring status update for order {} because current status is {}",
                    orderId, order.getStatus());
            return;
        }
        order.setStatus(status);
        orderRepository.save(order);
        log.info("Updated order {} status to {} ({})", orderId, status, reason);
    }
}
