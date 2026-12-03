package com.teamon5.livepick.profile.domain.vo;

import com.msa.common.core.error.BusinessException;
import com.teamon5.livepick.profile.domain.exception.ProfileErrorCode;

public record DisplayName(String value) {

    public DisplayName {
        if (value == null) {
            throw new BusinessException(ProfileErrorCode.INVALID_DISPLAY_NAME, "display name");
        }
        value = value.trim();
        if (value.isEmpty() || value.length() > 50) {
            throw new BusinessException(ProfileErrorCode.INVALID_DISPLAY_NAME, "display name");
        }
    }

    public static DisplayName of(String raw) {
        return new DisplayName(raw);
    }
}
