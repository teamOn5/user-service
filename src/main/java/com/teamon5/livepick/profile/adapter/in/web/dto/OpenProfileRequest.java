package com.teamon5.livepick.profile.adapter.in.web.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;

public record OpenProfileRequest(
        @Schema(description = "가입한 계정 uuid", example = "11111111-1111-4111-8111-111111111111")
        @NotBlank String accountUuid,
        @Schema(description = "계정 역할(선택). MEMBER(구매자) 또는 SELLER(판매자). 없으면 MEMBER",
                example = "MEMBER")
        String accountRole,
        @Schema(description = "2~20자 한글·영문·숫자·_, 다른 계정과 겹치면 안 된다", example = "구매자01")
        @NotBlank String nickname,
        @Schema(description = "표시 이름, 1~50자", example = "홍길동")
        @NotBlank String displayName,
        @Schema(description = "연락처(선택), 100자 이하·줄바꿈 불가. 소셜 가입은 보내지 않는다", example = "010-1234-5678")
        String contact
) {
}
