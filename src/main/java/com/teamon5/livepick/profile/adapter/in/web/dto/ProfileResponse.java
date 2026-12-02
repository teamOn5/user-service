package com.teamon5.livepick.profile.adapter.in.web.dto;

import com.teamon5.livepick.profile.application.view.ProfileView;

public record ProfileResponse(
        String accountUuid,
        String nickname,
        String displayName,
        String imageRef,
        String gradeLabel,
        String contact
) {

    public static ProfileResponse from(ProfileView view) {
        return new ProfileResponse(
                view.accountUuid(),
                view.nickname(),
                view.displayName(),
                view.imageRef(),
                view.gradeLabel(),
                view.contact()
        );
    }
}
