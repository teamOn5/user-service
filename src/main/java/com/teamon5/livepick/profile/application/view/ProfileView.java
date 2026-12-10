package com.teamon5.livepick.profile.application.view;

import com.teamon5.livepick.profile.domain.model.Profile;
import java.time.Instant;

public record ProfileView(
        String accountUuid,
        String role,
        String nickname,
        String displayName,
        String imageRef,
        String contact,
        Instant updatedAt
) {

    public static ProfileView from(Profile profile) {
        return new ProfileView(
                profile.accountUuid().value(),
                profile.type().role(),
                profile.nickname() == null ? null : profile.nickname().value(),
                profile.displayName() == null ? null : profile.displayName().value(),
                profile.imageRef().value(),
                profile.contact().value(),
                profile.updatedAt()
        );
    }
}
