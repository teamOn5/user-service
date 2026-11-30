package com.teamon5.livepick.auth.domain.vo;

import com.teamon5.livepick.auth.domain.exception.AuthErrorCode;
import com.teamon5.livepick.auth.domain.exception.BusinessException;
import java.util.regex.Pattern;

/**
 * 6자리 숫자 OTP 인증 코드 값 객체
 */
public record OtpCode(String value) {

    private static final Pattern SIX_DIGITS = Pattern.compile("^[0-9]{6}$");

    public OtpCode {
        if (value == null || !SIX_DIGITS.matcher(value).matches()) {
            throw new BusinessException(AuthErrorCode.INVALID_OTP_CODE);
        }
    }

    public static OtpCode of(String raw) {
        return new OtpCode(raw);
    }

    @Override
    public String toString() {
        return "OtpCode[***]";
    }
}
