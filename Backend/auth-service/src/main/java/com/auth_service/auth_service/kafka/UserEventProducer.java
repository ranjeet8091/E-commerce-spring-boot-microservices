package com.auth_service.auth_service.kafka;


import com.auth_service.auth_service.dto.UserRegisteredEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
@Slf4j
public class UserEventProducer {

    private final KafkaTemplate<String, Object> kafkaTemplate;

    @Value("${app.kafka.topic.user-events}")
    private String userEventsTopic;

    public void publishUserRegistered(UserRegisteredEvent event) {
        log.info("Publishing USER_REGISTERED event for userId={}, email={}", event.getUserId(), event.getEmail());
        kafkaTemplate.send(userEventsTopic, String.valueOf(event.getUserId()), event);
    }
}