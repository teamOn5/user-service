package com.teamon5.livepick.auth.adapter.out.persistence;

import com.teamon5.livepick.auth.application.port.out.AuthOutboxPort;
import com.teamon5.livepick.auth.domain.event.UserLoggedInEvent;
import com.teamon5.livepick.auth.domain.event.UserLoggedOutEvent;
import com.teamon5.livepick.auth.domain.event.UserSoftDeletedEvent;
import com.teamon5.livepick.auth.domain.event.UserSignedUpEvent;
import java.time.Instant;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

/**
 * MySQL JPA 기반 인증 Outbox 이벤트 저장 어댑터
 */
@Repository
@RequiredArgsConstructor
public class OutboxPersistenceAdapter implements AuthOutboxPort {

    private final AuthOutboxJpaRepository authOutboxJpaRepository;

    @Override
    public void saveLoggedIn(UserLoggedInEvent event) {
        String payload = String.format(
            "{\"eventId\":\"%s\",\"eventType\":\"USER_LOGGED_IN\",\"userUuid\":\"%s\",\"loginType\":\"%s\",\"occurredAt\":\"%s\"}",
            escape(event.eventId()),
            escape(event.userUuid()),
            escape(event.loginType()),
            escape(event.occurredAt().toString())
        );
        saveOutbox(event.eventId(), "USER_LOGGED_IN", event.userUuid(), payload, event.occurredAt());
    }

    @Override
    public void saveLoggedOut(UserLoggedOutEvent event) {
        saveSimpleEvent(event.eventId(), "USER_LOGGED_OUT", event.userUuid(), event.occurredAt());
    }

    @Override
    public void saveSoftDeleted(UserSoftDeletedEvent event) {
        saveSimpleEvent(event.eventId(), "USER_SOFT_DELETED", event.userUuid(), event.occurredAt());
    }

    @Override
    public void saveSignedUp(UserSignedUpEvent event) {
        String payload = String.format(
            "{\"userUuid\":\"%s\",\"email\":\"%s\",\"role\":\"%s\",\"status\":\"%s\",\"createdAt\":\"%s\"}",
            escape(event.userUuid()),
            escape(event.email()),
            escape(event.role()),
            escape(event.status()),
            escape(event.createdAt().toString())
        );
        authOutboxJpaRepository.saveAndFlush(new AuthOutboxJpaEntity(
            event.eventId(), "USER_SIGNED_UP", event.userUuid(), payload, event.createdAt()
        ));
    }

    private void saveSimpleEvent(String eventId, String eventType, String userUuid, Instant occurredAt) {
        String payload = String.format(
            "{\"eventId\":\"%s\",\"eventType\":\"%s\",\"userUuid\":\"%s\",\"occurredAt\":\"%s\"}",
            escape(eventId),
            escape(eventType),
            escape(userUuid),
            escape(occurredAt.toString())
        );
        saveOutbox(eventId, eventType, userUuid, payload, occurredAt);
    }

    private void saveOutbox(String eventId, String eventType, String aggregateId, String payload, Instant createdAt) {
        authOutboxJpaRepository.save(new AuthOutboxJpaEntity(eventId, eventType, aggregateId, payload, createdAt));
    }

    private static String escape(String value) {
        if (value == null) {
            return "";
        }
        StringBuilder sb = new StringBuilder(value.length());
        for (int i = 0; i < value.length(); i++) {
            char c = value.charAt(i);
            switch (c) {
                case '"' -> sb.append("\\\"");
                case '\\' -> sb.append("\\\\");
                case '\b' -> sb.append("\\b");
                case '\f' -> sb.append("\\f");
                case '\n' -> sb.append("\\n");
                case '\r' -> sb.append("\\r");
                case '\t' -> sb.append("\\t");
                default -> {
                    if (c < 0x20) {
                        sb.append(String.format("\\u%04x", (int) c));
                    } else {
                        sb.append(c);
                    }
                }
            }
        }
        return sb.toString();
    }
}
