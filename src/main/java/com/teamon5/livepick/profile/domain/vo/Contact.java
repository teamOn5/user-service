package com.teamon5.livepick.profile.domain.vo;

import com.msa.common.core.error.BusinessException;
import com.teamon5.livepick.profile.domain.exception.ProfileErrorCode;
import java.util.regex.Pattern;

public record Contact(String value) {

    private static final Pattern MOBILE = Pattern.compile("^01[016789]\\d{7,8}$");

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

    // 휴대폰 번호 변경용. 하이픈·공백을 빼고 숫자만 저장한다 (D-9). 기존 값 읽기는 of 로 그대로 둔다.
    public static Contact mobile(String raw) {
        String digits = raw == null ? "" : raw.replaceAll("[\\s-]", "");
        if (!MOBILE.matcher(digits).matches()) {
            throw new BusinessException(ProfileErrorCode.INVALID_CONTACT, "mobile");
        }
        return new Contact(digits);
    }
}
