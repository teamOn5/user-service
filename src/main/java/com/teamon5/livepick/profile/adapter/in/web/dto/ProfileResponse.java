package com.teamon5.livepick.profile.adapter.in.web.dto;

import com.teamon5.livepick.profile.application.view.ProfileView;
import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDateTime;
import java.time.ZoneId;

public record ProfileResponse(
        @Schema(description = "계정 uuid") String accountUuid,
        @Schema(description = "MEMBER / SELLER") String role,
        @Schema(description = "닉네임") String nickname,
        @Schema(description = "표시 이름") String displayName,
        @Schema(description = "프로필 사진 주소. 사진 저장소(U-07) 전까지 항상 null") String imageUrl,
        @Schema(description = "이미지 저장 경로, 없으면 null. 하위 호환용") String imageRef,
        @Schema(description = "연락처, 없으면 null") String contact,
        @Schema(description = "마지막 정보 변경 시각 (Asia/Seoul)") LocalDateTime updatedAt
) {

    private static final ZoneId ZONE = ZoneId.of("Asia/Seoul");

    public static ProfileResponse from(ProfileView view) {
        return new ProfileResponse(
                view.accountUuid(),
                view.role(),
                view.nickname(),
                view.displayName(),
                null,
                view.imageRef(),
                view.contact(),
                view.updatedAt() == null ? null : LocalDateTime.ofInstant(view.updatedAt(), ZONE)
        );
    }
}
