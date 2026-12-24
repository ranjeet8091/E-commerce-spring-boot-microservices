package com.auth_service.auth_service.kafka;


import com.auth_service.auth_service.dto.UserRegisteredEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.SendResult;
import org.springframework.stereotype.Service;

import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

@Service
@RequiredArgsConstructor
@Slf4j
public class UserEventProducer {

    private final KafkaTemplate<String, Object> kafkaTemplate;

    @Value("${app.kafka.topic.user-events}")
    private String userEventsTopic;

    @Value("${app.kafka.user-events.publish-timeout:10s}")
    private java.time.Duration publishTimeout;

    public void publishUserRegistered(UserRegisteredEvent event) {
        log.info("Publishing USER_REGISTERED event for userId={}, email={}", event.getUserId(), event.getEmail());
        try {
            SendResult<String, Object> result = kafkaTemplate
                    .send(userEventsTopic, String.valueOf(event.getUserId()), event)
                    .get(publishTimeout.toMillis(), TimeUnit.MILLISECONDS);
            log.info("Published USER_REGISTERED event for userId={} to topic={} partition={} offset={}",
                    event.getUserId(),
                    result.getRecordMetadata().topic(),
                    result.getRecordMetadata().partition(),
                    result.getRecordMetadata().offset());
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException(
                    "Interrupted while publishing registration event for userId=" + event.getUserId(), exception);
        } catch (ExecutionException | TimeoutException exception) {
            log.error("Failed to publish USER_REGISTERED event for userId={}", event.getUserId(), exception);
            throw new IllegalStateException(
                    "Could not publish registration event for userId=" + event.getUserId(), exception);
        }
    }
}