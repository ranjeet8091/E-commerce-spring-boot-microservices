package com.notification_service.notification_servic.kafka;

import com.notification_service.notification_servic.service.NotificationService;
import lombok.RequiredArgsConstructor;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class OrderEventConsumer {

    private final NotificationService notificationService;

    @KafkaListener(topics = "${app.kafka.topic.order-events}", groupId = "${spring.kafka.consumer.group-id}")
    public void handleOrderEvent(String message) {
        notificationService.handleOrderEvent(message);
    }

    @KafkaListener(topics = "${app.kafka.topic.inventory-events}", groupId = "${spring.kafka.consumer.group-id}")
    public void handleInventoryEvent(String message) {
        notificationService.handleOrderEvent(message);
    }

    @KafkaListener(topics = "${app.kafka.topic.payment-events}", groupId = "${spring.kafka.consumer.group-id}")
    public void handlePaymentEvent(String message) {
        notificationService.handleOrderEvent(message);
    }
}
