package com.order_service.order_service.kafka;

import com.order_service.order_service.dto.OrderCreatedEvent;
import com.order_service.order_service.exception.OrderEventPublishException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.kafka.common.KafkaException;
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
public class OrderEventProducer {

    private final KafkaTemplate<String, Object> kafkaTemplate;

    @Value("${app.kafka.topic.order-events}")
    private String orderEventsTopic;

    @Value("${app.kafka.order-events.publish-timeout:10s}")
    private java.time.Duration publishTimeout;

    public void publishOrderCreated(OrderCreatedEvent event) {
        try {
            SendResult<String, Object> result = kafkaTemplate
                    .send(orderEventsTopic, event.orderNumber(), event)
                    .get(publishTimeout.toMillis(), TimeUnit.MILLISECONDS);
            log.info("Published ORDER_CREATED event for orderNumber={} to topic={} partition={} offset={}",
                    event.orderNumber(),
                    result.getRecordMetadata().topic(),
                    result.getRecordMetadata().partition(),
                    result.getRecordMetadata().offset());
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw new OrderEventPublishException(
                    "Interrupted while publishing event for orderNumber=" + event.orderNumber(), exception);
        } catch (ExecutionException | TimeoutException exception) {
            log.error("Failed to publish ORDER_CREATED event for orderNumber={}", event.orderNumber(), exception);
            throw new OrderEventPublishException(
                    "Could not publish event for orderNumber=" + event.orderNumber(), exception);
        } catch (KafkaException exception) {
            log.error("Could not create or serialize ORDER_CREATED event for orderNumber={}",
                    event.orderNumber(), exception);
            throw new OrderEventPublishException(
                    "Could not prepare event for orderNumber=" + event.orderNumber(), exception);
        }
    }
}
