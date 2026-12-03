package com.teamon5.livepick.profile.adapter.out.persistence;

import com.teamon5.livepick.profile.application.port.out.ProfileOutboxPort;
import com.teamon5.livepick.profile.domain.event.ProfileEvent;
import org.springframework.stereotype.Component;

@Component
public class ProfileOutboxPersistenceAdapter implements ProfileOutboxPort {

    private final ProfileOutboxJpaRepository outbox;

    public ProfileOutboxPersistenceAdapter(ProfileOutboxJpaRepository outbox) {
        this.outbox = outbox;
    }

    @Override
    public void append(ProfileEvent event) {
        outbox.save(new ProfileOutboxJpaEntity(
                event.eventId(),
                event.type(),
                event.accountUuid(),
                payload(event),
                event.occurredAt()
        ));
    }

    private static String payload(ProfileEvent event) {
        return "{"
                + "\"accountUuid\":" + quote(event.accountUuid())
                + ",\"nickname\":" + quote(event.nickname())
                + ",\"displayName\":" + quote(event.displayName())
                + ",\"imageRef\":" + quote(event.imageRef())
                + ",\"gradeLabel\":" + quote(event.gradeLabel())
                + ",\"contact\":" + quote(event.contact())
                + "}";
    }

    private static String quote(String value) {
        if (value == null) {
            return "null";
        }
        return "\"" + value
                .replace("\\", "\\\\")
                .replace("\"", "\\\"")
                + "\"";
    }
}
