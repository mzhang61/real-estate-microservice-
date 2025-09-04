package realestateparent.authservice.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import realestateparent.authservice.dtos.CreateUserResponse;
import realestateparent.authservice.dtos.LoginRequest;
import realestateparent.authservice.dtos.RefreshRequest;
import realestateparent.authservice.dtos.RegisterRequest;
import realestateparent.authservice.dtos.TokenResponse;
import realestateparent.authservice.service.AuthService;

import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;

    /**
     * Register a user (BUYER / AGENT / ADMIN) via JSON body.
     * Returns the new auth user id + echo email/role.
     */
    @PostMapping("/register")
    public CreateUserResponse register(@Valid @RequestBody RegisterRequest req) {
        Long createdId = authService.register(req);
        return new CreateUserResponse(createdId, req.email(), req.role());
    }

    /**
     * Login with email/password, returns access/refresh tokens.
     */
    @PostMapping("/login")
    public ResponseEntity<TokenResponse> login(@Valid @RequestBody LoginRequest req) {
        return ResponseEntity.ok(authService.login(req));
    }

    /**
     * Test endpoint to verify Bearer token parsing.
     */
    @GetMapping("/whoami")
    public ResponseEntity<Map<String, Object>> whoami(Authentication authentication) {
        if (authentication == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of("error", "Unauthenticated"));
        }
        Map<String, Object> result = new HashMap<>();
        result.put("name", authentication.getName());            // principal (we map to sub/email per your SecurityConfig)
        result.put("authorities", authentication.getAuthorities());
        return ResponseEntity.ok(result);
    }

    /**
     * Exchange refresh token for a new access/refresh token pair.
     */
    @PostMapping("/refresh")
    public ResponseEntity<TokenResponse> refresh(@Valid @RequestBody RefreshRequest req) {
        return ResponseEntity.ok(authService.refresh(req));
    }

    /**
     * Delete an auth user by id.
     * NOTE: Path matches user-service Feign client: DELETE /api/auth/users/{id}
     */
    @DeleteMapping("/users/{id}")
    public ResponseEntity<?> delete(@PathVariable Long id) {
        authService.deleteById(id);
        return ResponseEntity.ok(Map.of("message", "User deleted successfully"));
    }
}