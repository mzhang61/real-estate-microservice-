package userservice.userservice.dto;


public record CreateUserRequest (
        String firstName,
        String lastName,
        String email,
        String password,   // must be "password" to match auth-service
        String role
) {}
