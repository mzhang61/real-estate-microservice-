package userservice.userservice.service;

import lombok.RequiredArgsConstructor;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class UserEventPublisher {

    private final KafkaTemplate<String, String> kafka;

    public void publishUserDeleted(Long authUserId) {
        kafka.send("user-events", "USER_DELETED:" + authUserId);
    }
}
