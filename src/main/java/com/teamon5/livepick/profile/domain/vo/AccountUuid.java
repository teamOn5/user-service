package com.teamon5.livepick.profile.domain.vo;

import com.msa.common.core.error.BusinessException;
import com.teamon5.livepick.profile.domain.exception.ProfileErrorCode;
import java.util.UUID;

public record AccountUuid(String value) {

    public AccountUuid {
        if (value == null || value.isBlank()) {
            throw new BusinessException(ProfileErrorCode.ACCOUNT_ID_REQUIRED, "X-Account-Id missing");
        }
        try {
            value = UUID.fromString(value.trim()).toString();
        } catch (IllegalArgumentException ex) {
            throw new BusinessException(ProfileErrorCode.ACCOUNT_ID_INVALID, "account uuid format");
        }
    }

    public static AccountUuid parse(String raw) {
        return new AccountUuid(raw);
    }
}
