package com.teamon5.livepick.auth.domain.vo;

import com.teamon5.livepick.auth.domain.exception.AuthErrorCode;
import com.teamon5.livepick.auth.domain.exception.BusinessException;
import java.nio.charset.StandardCharsets;

/**
 * 원문 비밀번호 값 객체 (codePointCount 10~20자, UTF-8 72바이트 이하, 공백 불가, 4종 중 3종 이상 조합)
 */
public record RawPassword(String value) {

    private static final int MIN_CODE_POINTS = 10;
    private static final int MAX_CODE_POINTS = 20;
    private static final int MAX_UTF8_BYTES = 72;

    public RawPassword {
        validate(value);
    }

    public static RawPassword of(String raw) {
        return new RawPassword(raw);
    }

    private static void validate(String raw) {
        if (raw == null) {
            throw new BusinessException(AuthErrorCode.INVALID_PASSWORD_POLICY);
        }
        int length = raw.codePointCount(0, raw.length());
        if (length < MIN_CODE_POINTS || length > MAX_CODE_POINTS) {
            throw new BusinessException(AuthErrorCode.INVALID_PASSWORD_POLICY);
        }
        if (raw.getBytes(StandardCharsets.UTF_8).length > MAX_UTF8_BYTES) {
            throw new BusinessException(AuthErrorCode.INVALID_PASSWORD_POLICY);
        }
        boolean hasUpper = false;
        boolean hasLower = false;
        boolean hasDigit = false;
        boolean hasSpecial = false;

        for (int i = 0; i < raw.length(); ) {
            int cp = raw.codePointAt(i);
            i += Character.charCount(cp);
            if (Character.isWhitespace(cp) || Character.isSpaceChar(cp)) {
                throw new BusinessException(AuthErrorCode.INVALID_PASSWORD_POLICY);
            }
            if (cp >= 'A' && cp <= 'Z') {
                hasUpper = true;
            } else if (cp >= 'a' && cp <= 'z') {
                hasLower = true;
            } else if (cp >= '0' && cp <= '9') {
                hasDigit = true;
            } else {
                hasSpecial = true;
            }
        }

        int categories = (hasUpper ? 1 : 0) + (hasLower ? 1 : 0) + (hasDigit ? 1 : 0) + (hasSpecial ? 1 : 0);
        if (categories < 3) {
            throw new BusinessException(AuthErrorCode.INVALID_PASSWORD_POLICY);
        }
    }

    @Override
    public String toString() {
        return "RawPassword[***]";
    }
}
