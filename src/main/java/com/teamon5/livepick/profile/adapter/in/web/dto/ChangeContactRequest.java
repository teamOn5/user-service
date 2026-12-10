package com.teamon5.livepick.profile.adapter.in.web.dto;

import io.swagger.v3.oas.annotations.media.Schema;

public record ChangeContactRequest(
        @Schema(description = "필수. 휴대폰 번호 01[016789] + 7~8자리. 하이픈은 있어도 없어도 되고 숫자만 저장한다",
                example = "010-1234-5678")
        String contact
) {
}
