package com.teamon5.livepick.profile.adapter.in.web.dto;

public record UpdateProfileRequest(
        String nickname,
        String displayName,
        String imageRef,
        String contact
) {
}
