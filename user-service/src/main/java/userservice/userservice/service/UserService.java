package userservice.userservice.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import userservice.userservice.dto.CreateUserRequest;
import userservice.userservice.entities.UserProfile;
import userservice.userservice.feign.AuthClient;
import userservice.userservice.repositories.UserProfileRepository;

import java.time.Instant;

@Slf4j
@Service
@RequiredArgsConstructor
public class UserService {

    private final UserProfileRepository profiles;
    private final AuthClient authClient;
    private final UserEventPublisher events;

    /**
     * Create an AGENT:
     * 1) call auth-service to register (via Feign)
     * 2) create local profile
     */
    @Transactional
    public Long createAgent(String firstName, String lastName, String email, String rawPassword) {
        log.info("CreateAgent request: firstName='{}', lastName='{}', email='{}'", firstName, lastName, email);

        // Optional pre-check to avoid DB unique violation surfacing as 500
        if (profiles.existsByEmail(email)) {
            throw new DataIntegrityViolationException("Email already exists");
        }

        // 1) downstream create in auth-service (field must be 'password')
        var created = authClient.createUser(new CreateUserRequest(
                firstName, lastName, email, /* password= */ rawPassword, "AGENT"
        ));
        Long authUserId = created.id();
        log.info("CreateAgent downstream created authUserId={}", authUserId);

        // 2) local profile
        var profile = UserProfile.builder()
                .authUserId(authUserId)
                .firstName(firstName)
                .lastName(lastName)
                .email(email)
                .createdAt(Instant.now())
                .build();
        profiles.save(profile);

        return authUserId;
    }

    /**
     * Delete user both in auth-service and locally, then publish event (best effort).
     */
    @Transactional
    public void deleteUser(Long authUserId) {
        // 1) downstream delete
        authClient.deleteUser(authUserId);

        // 2) local delete
        profiles.findByAuthUserId(authUserId).ifPresent(profiles::delete);

        // 3) publish event (do not fail the whole request if Kafka is down)
        try {
            events.publishUserDeleted(authUserId);
        } catch (Exception ignore) {
            log.warn("Kafka publish failed for user {}", authUserId, ignore);
        }
    }

    /**
     * Read current user's profile by authUserId.
     * Used by GET /api/users/me
     */
    @Transactional(readOnly = true)
    public UserProfile me(Long authUserId) {
        return profiles.findByAuthUserId(authUserId)
                .orElseThrow(() -> new IllegalArgumentException("Profile not found"));
    }

    /**
     * Update current user's profile fields (nullable fields are ignored).
     * Used by PUT /api/users/me
     */
    @Transactional
    public UserProfile updateMe(Long authUserId, String firstName, String lastName, String phone, String avatarUrl) {
        var p = profiles.findByAuthUserId(authUserId)
                .orElseThrow(() -> new IllegalArgumentException("Profile not found"));

        if (firstName != null && !firstName.isBlank()) p.setFirstName(firstName);
        if (lastName != null && !lastName.isBlank()) p.setLastName(lastName);
        if (phone != null && !phone.isBlank()) p.setPhone(phone);
        if (avatarUrl != null && !avatarUrl.isBlank()) p.setAvatarUrl(avatarUrl);

        p.setUpdatedAt(Instant.now());
        return profiles.save(p);
    }
}