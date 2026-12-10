package com.teamon5.livepick.profile.adapter.in.web.dto;

import io.swagger.v3.oas.annotations.media.Schema;

public record UpdateProfileRequest(
        @Schema(description = "필수. 2~20자 한글·영문·숫자·_, 다른 계정과 겹치면 안 된다", example = "구매자01")
        String nickname,
        @Schema(description = "필수. 표시 이름, 1~50자", example = "홍길동")
        String displayName,
        @Schema(description = "선택. 이미지 저장 경로(255자 이하, 공백 불가). 비우면 이미지 삭제",
                example = "profiles/11111111/avatar.png")
        String imageRef,
        @Schema(description = "선택. 연락처(100자 이하, 줄바꿈 불가). 비우면 연락처 삭제", example = "010-1234-5678")
        String contact
) {
}
