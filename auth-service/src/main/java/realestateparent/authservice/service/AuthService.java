package realestateparent.authservice.service;

import jakarta.persistence.EntityNotFoundException;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import realestateparent.authservice.dtos.LoginRequest;
import realestateparent.authservice.dtos.RefreshRequest;
import realestateparent.authservice.dtos.RegisterRequest;
import realestateparent.authservice.dtos.TokenResponse;
import realestateparent.authservice.entities.Role;
import realestateparent.authservice.entities.User;
import realestateparent.authservice.events.UserDeletedEvent;
import realestateparent.authservice.messaging.UserEventPublisher;
import realestateparent.authservice.repositories.UserRepository;
import realestateparent.authservice.security.JwtProvider;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserRepository users;
    private final PasswordEncoder encoder;
    private final JwtProvider jwt;
    private final UserEventPublisher publisher;

    /**
     * Generic register that supports BUYER / AGENT / ADMIN and returns the new user id.
     */
    @Transactional
    public Long register(RegisterRequest req) {
        if (users.existsByEmail(req.email())) {
            throw new IllegalArgumentException("Email already registered");
        }
        Role role = parseRole(req.role());

        User user = new User();
        user.setFirstName(req.firstName());
        user.setLastName(req.lastName());
        user.setEmail(req.email());
        user.setPasswordHash(encoder.encode(req.password()));
        user.setRole(role);

        users.save(user);
        return user.getId();
    }

    public TokenResponse login(LoginRequest req) {
        User user = users.findByEmail(req.email())
                .orElseThrow(() -> new EntityNotFoundException("User not found"));
        if (!encoder.matches(req.password(), user.getPasswordHash())) {
            throw new IllegalArgumentException("Bad credentials");
        }

        String access = jwt.generateAccessToken(user.getId(), user.getEmail(), user.getRole());
        String refresh = jwt.generateRefreshToken(user.getId());

        return new TokenResponse(access, refresh, "Bearer", 3600);
    }

    public TokenResponse refresh(RefreshRequest req) {
        var jws = jwt.parse(req.refreshToken());
        if (!"refresh".equals(jws.getPayload().get("typ"))) {
            throw new IllegalArgumentException("Invalid refresh token");
        }
        Long uid = Long.valueOf(jws.getPayload().getSubject());
        User user = users.findById(uid)
                .orElseThrow(() -> new EntityNotFoundException("User not found"));

        String access = jwt.generateAccessToken(user.getId(), user.getEmail(), user.getRole());
        String refresh = jwt.generateRefreshToken(user.getId());
        return new TokenResponse(access, refresh, "Bearer", 3600);
    }

    @Transactional
    public void deleteById(Long id) {
        User user = users.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("User not found"));
        users.delete(user);
        publisher.publishUserDeleted(UserDeletedEvent.builder().id(id).build());
    }

    // --- helpers ---

    private Role parseRole(String roleStr) {
        if (roleStr == null) {
            throw new IllegalArgumentException("Role is required");
        }
        try {
            return Role.valueOf(roleStr.trim().toUpperCase());
        } catch (IllegalArgumentException ex) {
            throw new IllegalArgumentException("Unsupported role: " + roleStr + " (expected BUYER/AGENT/ADMIN)");
        }
    }
}