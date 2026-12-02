package com.teamon5.livepick.profile.adapter.in.web.dto;

import jakarta.validation.constraints.NotBlank;

public record OpenProfileRequest(
        @NotBlank String accountUuid,
        @NotBlank String nickname,
        @NotBlank String displayName,
        @NotBlank String contact
) {
}
