package com.teamon5.livepick.profile.domain.vo;

import com.msa.common.core.error.BusinessException;
import com.teamon5.livepick.profile.domain.exception.ProfileErrorCode;

public record ImageRef(String value) {

    public ImageRef {
        if (value != null && (value.isBlank() || value.length() > 255 || hasWhitespace(value))) {
            throw new BusinessException(ProfileErrorCode.INVALID_IMAGE, "image ref");
        }
    }

    public static ImageRef of(String raw) {
        if (raw == null || raw.isBlank()) {
            return new ImageRef(null);
        }
        return new ImageRef(raw.trim());
    }

    private static boolean hasWhitespace(String value) {
        return value.chars().anyMatch(Character::isWhitespace);
    }
}
