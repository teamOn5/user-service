package com.teamon5.livepick.auth.domain.event;

import java.time.Instant;

/**
 * 로그아웃 완료 도메인 이벤트
 */
public record UserLoggedOutEvent(
    String eventId,
    String userUuid,
    Instant occurredAt
) {
}
