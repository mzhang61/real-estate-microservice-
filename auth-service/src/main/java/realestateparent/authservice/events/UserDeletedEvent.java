package realestateparent.authservice.events;

import lombok.Builder;

@Builder
public record UserDeletedEvent(Long id) {}