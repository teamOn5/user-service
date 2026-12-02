package com.teamon5.livepick.profile.domain.vo;

import com.msa.common.core.error.BusinessException;
import com.teamon5.livepick.profile.domain.exception.ProfileErrorCode;

public record Contact(String value) {

    public Contact {
        if (value != null && (value.isBlank() || value.length() > 100 || value.indexOf('\n') >= 0 || value.indexOf('\r') >= 0)) {
            throw new BusinessException(ProfileErrorCode.INVALID_CONTACT, "contact");
        }
    }

    public static Contact of(String raw) {
        if (raw == null || raw.isBlank()) {
            return new Contact(null);
        }
        return new Contact(raw.trim());
    }
}
