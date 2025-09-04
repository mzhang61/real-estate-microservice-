package userservice.userservice.controller;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Size;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import userservice.userservice.entities.UserProfile;
import userservice.userservice.service.UserService;

import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/users")
@RequiredArgsConstructor
public class MeController {

    private final UserService userService;

    /**
     * GET /api/users/me
     * Returns the current user's profile.
     * - Reads principal from Authentication (set by your JwtAuthFilter as JWT "sub").
     * - Safely parses numeric user id; returns 400 if principal is not numeric.
     * - Returns 404 if profile not found (instead of 500).
     * - Returns a thin DTO map instead of the JPA entity.
     */
    @GetMapping("/me")
    public ResponseEntity<?> me(Authentication auth) {
        if (auth == null || auth.getName() == null) {
            return ResponseEntity.status(401).body(Map.of("error", "Unauthenticated"));
        }

        Long authUserId = tryParseLong(auth.getName());
        if (authUserId == null) {
            // If someday your principal becomes email, change this logic to use email instead.
            return ResponseEntity.badRequest().body(Map.of("error", "Principal is not a numeric user id"));
        }

        try {
            UserProfile profile = userService.me(authUserId); // may throw IllegalArgumentException("Profile not found")
            return ResponseEntity.ok(toDto(profile));
        } catch (IllegalArgumentException ex) {
            if ("Profile not found".equals(ex.getMessage())) {
                return ResponseEntity.status(404).body(Map.of("error", "User profile not found"));
            }
            // Any other IllegalArgumentException → 400
            return ResponseEntity.badRequest().body(Map.of("error", ex.getMessage()));
        } catch (Exception ex) {
            // Safety net: do not leak 500 without context
            return ResponseEntity.status(500).body(Map.of("error", "Internal error"));
        }
    }

    /**
     * PUT /api/users/me
     * Updates basic fields of the current user's profile.
     * - Same principal parsing & error handling as GET.
     * - Returns a small result payload.
     */
    @PutMapping("/me")
    public ResponseEntity<?> updateMe(Authentication auth, @Valid @RequestBody UpdateMeReq req) {
        if (auth == null || auth.getName() == null) {
            return ResponseEntity.status(401).body(Map.of("error", "Unauthenticated"));
        }

        Long authUserId = tryParseLong(auth.getName());
        if (authUserId == null) {
            return ResponseEntity.badRequest().body(Map.of("error", "Principal is not a numeric user id"));
        }

        try {
            UserProfile updated = userService.updateMe(authUserId, req.firstName, req.lastName, req.phone, req.avatarUrl);
            Map<String, Object> resp = new HashMap<>();
            resp.put("message", "updated");
            resp.put("profileId", updated.getId());
            resp.put("profile", toDto(updated)); // optional: include DTO
            return ResponseEntity.ok(resp);
        } catch (IllegalArgumentException ex) {
            if ("Profile not found".equals(ex.getMessage())) {
                return ResponseEntity.status(404).body(Map.of("error", "User profile not found"));
            }
            return ResponseEntity.badRequest().body(Map.of("error", ex.getMessage()));
        } catch (Exception ex) {
            return ResponseEntity.status(500).body(Map.of("error", "Internal error"));
        }
    }

    // --- DTO + helpers ---

    /** Convert entity to a thin DTO map to avoid lazy-loading/serialization issues. */
    private Map<String, Object> toDto(UserProfile p) {
        Map<String, Object> m = new HashMap<>();
        m.put("id", p.getId());
        m.put("authUserId", p.getAuthUserId());
        m.put("email", p.getEmail());
        m.put("firstName", p.getFirstName());
        m.put("lastName", p.getLastName());
        m.put("phone", p.getPhone());
        m.put("avatarUrl", p.getAvatarUrl());
        m.put("createdAt", p.getCreatedAt());
        m.put("updatedAt", p.getUpdatedAt());
        return m;
    }

    /** Try to parse a Long; return null if not numeric. */
    private Long tryParseLong(String s) {
        try {
            return (s == null) ? null : Long.valueOf(s);
        } catch (NumberFormatException e) {
            return null;
        }
    }

    @Data
    public static class UpdateMeReq {
        // Keep validation light; controller already guards nulls.
        @Size(min = 1, max = 50) public String firstName;
        @Size(min = 1, max = 50) public String lastName;
        @Size(max = 30) public String phone;
        @Size(max = 255) public String avatarUrl;
    }
}