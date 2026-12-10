package com.teamon5.livepick.application.view;

import com.teamon5.livepick.domain.model.Profile;

public record ProfileView(
        String accountUuid,
        String nickname,
        String displayName,
        String imageRef,
        String contact
) {

    public static ProfileView from(Profile profile) {
        return new ProfileView(
                profile.accountUuid().value(),
                profile.nickname() == null ? null : profile.nickname().value(),
                profile.displayName() == null ? null : profile.displayName().value(),
                profile.imageRef().value(),
                profile.contact().value()
        );
    }
}
