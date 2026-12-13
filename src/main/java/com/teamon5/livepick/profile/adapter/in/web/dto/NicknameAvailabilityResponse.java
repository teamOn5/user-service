package com.teamon5.livepick.profile.adapter.in.web.dto;

import com.teamon5.livepick.profile.application.view.NicknameAvailabilityView;
import io.swagger.v3.oas.annotations.media.Schema;

public record NicknameAvailabilityResponse(
        @Schema(description = "앞뒤 공백을 뺀 닉네임") String nickname,
        @Schema(description = "쓸 수 있으면 true. 내 현재 닉네임이면 true") boolean available
) {

    public static NicknameAvailabilityResponse from(NicknameAvailabilityView view) {
        return new NicknameAvailabilityResponse(view.nickname(), view.available());
    }
}
