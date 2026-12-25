package com.notification_service.notification_servic.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.notification_service.notification_servic.dto.NotificationResponse;
import com.notification_service.notification_servic.entity.Notification;
import com.notification_service.notification_servic.repository.NotificationRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;

import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
public class NotificationService {

    private final NotificationRepository notificationRepository;
    private final ObjectMapper objectMapper = new ObjectMapper();

    @Transactional
    public void handleOrderEvent(String rawEvent) {
        try {
            JsonNode event = objectMapper.readTree(rawEvent);
            String type = text(event, "eventType");
            Long orderId = event.path("orderId").asLong();
            String orderNumber = text(event, "orderNumber");
            String userId = text(event, "userId");
            String status = text(event, "status");
            String detail = text(event, "message");

            if (orderId == null || orderId <= 0 || userId == null || userId.isBlank()) {
                throw new IllegalArgumentException("Notification event is missing orderId or userId");
            }

            String eventKey = type + ":" + orderNumber;
            if (notificationRepository.existsByEventKey(eventKey)) {
                return;
            }

            String title;
            String message;
            switch (type) {
                case "ORDER_CREATED" -> {
                    title = "Order received";
                    message = "Your order " + orderNumber + " was received and is awaiting confirmation.";
                }
                case "INVENTORY_RESERVED" -> {
                    title = "Order stock reserved";
                    message = "Stock has been reserved for order " + orderNumber + ".";
                }
                case "INVENTORY_REJECTED" -> {
                    title = "Order unavailable";
                    message = "Order " + orderNumber + " could not be fulfilled: " + detail;
                }
                case "PAYMENT_SUCCEEDED" -> {
                    title = "Payment successful";
                    message = "Sandbox payment for order " + orderNumber + " succeeded. No real charge was made.";
                }
                case "PAYMENT_FAILED" -> {
                    title = "Payment failed";
                    message = "Sandbox payment for order " + orderNumber + " failed: " + detail;
                }
                default -> {
                    log.debug("Ignoring unsupported notification event type={}", type);
                    return;
                }
            }

            notificationRepository.save(Notification.builder()
                    .eventKey(eventKey)
                    .userId(userId)
                    .orderId(orderId)
                    .eventType(type)
                    .title(title)
                    .message(message)
                    .build());
        } catch (com.fasterxml.jackson.core.JsonProcessingException exception) {
            log.error("Could not deserialize notification event", exception);
            throw new IllegalArgumentException("Invalid notification event", exception);
        }
    }

    @Transactional(readOnly = true)
    public List<NotificationResponse> getMyNotifications(Long userId) {
        return notificationRepository.findByUserIdOrderByCreatedAtDesc(String.valueOf(userId))
                .stream().map(this::toResponse).toList();
    }

    @Transactional
    public NotificationResponse markRead(Long userId, Long notificationId) {
        Notification notification = notificationRepository.findByIdAndUserId(
                        notificationId, String.valueOf(userId))
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Notification not found with id: " + notificationId));
        notification.setRead(true);
        return toResponse(notificationRepository.save(notification));
    }

    @Transactional
    public void deleteMyNotifications(Long userId) {
        notificationRepository.deleteByUserId(String.valueOf(userId));
    }

    private String text(JsonNode event, String field) {
        JsonNode value = event.get(field);
        return value == null || value.isNull() ? null : value.asText();
    }

    private NotificationResponse toResponse(Notification notification) {
        return new NotificationResponse(
                notification.getId(),
                notification.getOrderId(),
                notification.getEventType(),
                notification.getTitle(),
                notification.getMessage(),
                notification.isRead(),
                notification.getCreatedAt());
    }
}
