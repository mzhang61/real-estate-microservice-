package realestateparent.authservice.dtos;

public record CreateUserResponse(
        Long id,
        String email,
        String role
) {}