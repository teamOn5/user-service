package com.teamon5.livepick.auth.domain.event;

import java.time.Instant;

/**
 * 회원 탈퇴(소프트 딜리트) 완료 도메인 이벤트
 */
public record UserSoftDeletedEvent(
    String eventId,
    String userUuid,
    Instant occurredAt
) {
}
