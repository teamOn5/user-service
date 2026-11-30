package com.teamon5.livepick.auth.domain.event;

import java.time.Instant;

/**
 * 로그인 완료 도메인 이벤트
 */
public record UserLoggedInEvent(
    String eventId,
    String userUuid,
    String loginType,
    Instant occurredAt
) {
}
