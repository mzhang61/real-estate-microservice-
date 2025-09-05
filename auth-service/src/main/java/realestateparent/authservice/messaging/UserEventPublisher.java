package realestateparent.authservice.messaging;

import lombok.RequiredArgsConstructor;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;
import realestateparent.authservice.events.UserDeletedEvent;
import com.fasterxml.jackson.databind.ObjectMapper;

@Component
@RequiredArgsConstructor
public class UserEventPublisher {
    private final KafkaTemplate<String, String> kafka;
    private final ObjectMapper mapper = new ObjectMapper();

    public void publishUserDeleted(UserDeletedEvent event) {
        try {
            String json = mapper.writeValueAsString(event);
            kafka.send("user-deleted", json);
        } catch (Exception e) {
            // log error
        }
    }
}