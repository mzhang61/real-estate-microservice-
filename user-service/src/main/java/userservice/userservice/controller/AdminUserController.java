package userservice.userservice.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import userservice.userservice.dto.CreateAgentRequest;
import userservice.userservice.service.UserService;

import java.util.Map;

@RestController
@RequestMapping("/api/admin")
@RequiredArgsConstructor
public class AdminUserController {

    private final UserService userService;

    @PostMapping("/agents")
    public ResponseEntity<?> createAgent(@Valid @RequestBody CreateAgentRequest req) {
        Long id = userService.createAgent(req.firstName(), req.lastName(), req.email(), req.password());
        return ResponseEntity.status(201).body(Map.of("authUserId", id, "message", "Agent created"));
    }

    @DeleteMapping("/users/{authUserId}")
    public ResponseEntity<?> deleteUser(@PathVariable Long authUserId) {
        userService.deleteUser(authUserId);
        return ResponseEntity.ok(Map.of("message", "User deleted"));
    }
}