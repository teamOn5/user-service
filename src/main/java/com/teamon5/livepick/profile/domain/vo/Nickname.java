package com.teamon5.livepick.profile.domain.vo;

import com.msa.common.core.error.BusinessException;
import com.teamon5.livepick.profile.domain.exception.ProfileErrorCode;
import java.util.regex.Pattern;

public record Nickname(String value) {

    private static final Pattern PATTERN = Pattern.compile("^[가-힣a-zA-Z0-9_]{2,20}$");

    public Nickname {
        if (value == null) {
            throw new BusinessException(ProfileErrorCode.INVALID_NICKNAME, "nickname");
        }
        value = value.trim();
        if (!PATTERN.matcher(value).matches()) {
            throw new BusinessException(ProfileErrorCode.INVALID_NICKNAME, "nickname");
        }
    }

    public static Nickname of(String raw) {
        return new Nickname(raw);
    }
}
