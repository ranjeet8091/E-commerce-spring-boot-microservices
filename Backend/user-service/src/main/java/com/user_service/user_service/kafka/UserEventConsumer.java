package com.user_service.user_service.kafka;

import com.user_service.user_service.dto.UserRegisteredEvent;
import com.user_service.user_service.entity.UserProfile;
import com.user_service.user_service.repository.UserProfileRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@Slf4j
public class UserEventConsumer {

    private final UserProfileRepository userProfileRepository;

    @KafkaListener(topics = "${app.kafka.topic.user-events}", groupId = "${spring.kafka.consumer.group-id}")
    public void handleUserRegistered(UserRegisteredEvent event) {
        log.info("Received USER_REGISTERED event from Kafka for userId: {}", event.getUserId());

        if (userProfileRepository.existsById(event.getUserId())) {
            log.info("UserProfile already exists for userId: {}", event.getUserId());
            return;
        }

        UserProfile profile = UserProfile.builder()
                .id(event.getUserId())
                .fullName(event.getFullName() != null ? event.getFullName() : "User")
                .email(event.getEmail())
                .phone(event.getPhone())
                .role(event.getRole())
                .build();

        userProfileRepository.save(profile);
        log.info("Created UserProfile in userdb for userId: {}", event.getUserId());
    }
}
