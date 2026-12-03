package com.teamon5.livepick.profile.domain.event;

import com.teamon5.livepick.profile.domain.model.Profile;
import java.time.Instant;
import java.util.UUID;

public record ProfileEvent(
        String eventId,
        String type,
        String accountUuid,
        String nickname,
        String displayName,
        String imageRef,
        String gradeLabel,
        String contact,
        Instant occurredAt
) {

    public static final String OPENED = "PROFILE_OPENED";
    public static final String UPDATED = "PROFILE_UPDATED";
    public static final String GRADE_LABEL_COPIED = "PROFILE_GRADE_LABEL_COPIED";

    public static ProfileEvent opened(Profile profile, Instant occurredAt) {
        return of(OPENED, profile, occurredAt);
    }

    public static ProfileEvent updated(Profile profile, Instant occurredAt) {
        return of(UPDATED, profile, occurredAt);
    }

    public static ProfileEvent gradeLabelCopied(Profile profile, Instant occurredAt) {
        return of(GRADE_LABEL_COPIED, profile, occurredAt);
    }

    private static ProfileEvent of(String type, Profile profile, Instant occurredAt) {
        return new ProfileEvent(
                UUID.randomUUID().toString(),
                type,
                profile.accountUuid().value(),
                profile.nickname() == null ? null : profile.nickname().value(),
                profile.displayName() == null ? null : profile.displayName().value(),
                profile.imageRef().value(),
                profile.gradeLabel().value(),
                profile.contact().value(),
                occurredAt
        );
    }
}
