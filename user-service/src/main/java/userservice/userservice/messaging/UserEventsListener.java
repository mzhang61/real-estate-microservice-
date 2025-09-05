package userservice.userservice.messaging;


import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import userservice.userservice.repositories.UserProfileRepository;

@Component
@RequiredArgsConstructor
public class UserEventsListener {

    private final UserProfileRepository profiles;
    private final ObjectMapper mapper = new ObjectMapper();

    // listen to delete event from auth-service
    @KafkaListener(topics = "user-deleted", groupId = "user-service")
    public void onUserDeleted(String json) {
        try {
            JsonNode node = mapper.readTree(json);
            Long authUserId = node.get("id").asLong();
            profiles.findByAuthUserId(authUserId).ifPresent(profiles::delete);

        } catch (Exception ignore) {
        }
    }
}
