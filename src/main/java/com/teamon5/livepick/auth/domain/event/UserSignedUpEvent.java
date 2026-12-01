package com.teamon5.livepick.auth.domain.event;

import java.time.Instant;

public record UserSignedUpEvent(
    String eventId,
    String userUuid,
    String email,
    String role,
    String status,
    Instant createdAt
) {
}
