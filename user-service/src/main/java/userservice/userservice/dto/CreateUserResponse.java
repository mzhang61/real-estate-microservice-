package userservice.userservice.dto;

public record CreateUserResponse (
        Long id,
        String email,
        String role
) {}
