package com.teamon5.livepick.auth.domain.vo;

import com.teamon5.livepick.auth.domain.exception.AuthErrorCode;
import com.teamon5.livepick.auth.domain.exception.BusinessException;
import java.util.Locale;
import java.util.regex.Pattern;

/**
 * 정규화된 이메일 값 객체 (trim, 전체 254자·로컬 64자 제한, ASCII 형식, Locale.ROOT 소문자)
 */
public record EmailAddress(String value) {

    private static final int MAX_TOTAL_LENGTH = 254;
    private static final int MAX_LOCAL_LENGTH = 64;
    private static final int MAX_DOMAIN_LABEL_LENGTH = 63;
    private static final Pattern ASCII_EMAIL_PATTERN = Pattern.compile(
        "^[A-Za-z0-9!#$%&'*+/=?^_`{|}~-]+(?:\\.[A-Za-z0-9!#$%&'*+/=?^_`{|}~-]+)*"
            + "@[A-Za-z0-9]+(?:-+[A-Za-z0-9]+)*(?:\\.[A-Za-z0-9]+(?:-+[A-Za-z0-9]+)*)+$"
    );

    public EmailAddress {
        value = normalize(value);
    }

    public static EmailAddress of(String raw) {
        return new EmailAddress(raw);
    }

    private static String normalize(String raw) {
        if (raw == null) {
            throw new BusinessException(AuthErrorCode.INVALID_EMAIL_FORMAT);
        }
        String trimmed = raw.trim();
        if (trimmed.isEmpty() || trimmed.length() > MAX_TOTAL_LENGTH || !ASCII_EMAIL_PATTERN.matcher(trimmed).matches()) {
            throw new BusinessException(AuthErrorCode.INVALID_EMAIL_FORMAT);
        }
        int atIndex = trimmed.indexOf('@');
        if (atIndex <= 0 || atIndex > MAX_LOCAL_LENGTH) {
            throw new BusinessException(AuthErrorCode.INVALID_EMAIL_FORMAT);
        }
        for (String label : trimmed.substring(atIndex + 1).split("\\.")) {
            if (label.length() > MAX_DOMAIN_LABEL_LENGTH) {
                throw new BusinessException(AuthErrorCode.INVALID_EMAIL_FORMAT);
            }
        }
        return trimmed.toLowerCase(Locale.ROOT);
    }

    public String masked() {
        int atIndex = value.indexOf('@');
        String local = value.substring(0, atIndex);
        String domain = value.substring(atIndex);
        String visible = local.length() <= 2 ? local.substring(0, 1) : local.substring(0, 2);
        return visible + "***" + domain;
    }
}
