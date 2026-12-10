package com.teamon5.livepick.profile.adapter.in.web.dto;

import com.teamon5.livepick.profile.application.view.ProfileView;
import io.swagger.v3.oas.annotations.media.Schema;

public record ProfileResponse(
        @Schema(description = "계정 uuid") String accountUuid,
        @Schema(description = "닉네임") String nickname,
        @Schema(description = "표시 이름") String displayName,
        @Schema(description = "이미지 저장 경로, 없으면 null") String imageRef,
        @Schema(description = "등급 표시 (등급 정본의 복사본, 없으면 null)") String gradeLabel,
        @Schema(description = "연락처, 없으면 null") String contact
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
