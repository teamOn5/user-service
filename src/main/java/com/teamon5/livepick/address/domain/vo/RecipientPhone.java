package com.teamon5.livepick.address.domain.vo;

import com.msa.common.core.error.BusinessException;
import com.teamon5.livepick.address.domain.exception.AddressErrorCode;
import java.util.regex.Pattern;

// 하이픈을 넣어 보내도 받고, 숫자만 저장한다.
public record RecipientPhone(String value) {

    private static final Pattern PATTERN = Pattern.compile("^01[016789]\\d{7,8}$");

    public RecipientPhone {
        if (value == null || !PATTERN.matcher(value).matches()) {
            throw new BusinessException(AddressErrorCode.INVALID_ADDRESS, "phone");
        }
    }

    public static RecipientPhone of(String raw) {
        if (raw == null) {
            throw new BusinessException(AddressErrorCode.INVALID_ADDRESS, "phone");
        }
        return new RecipientPhone(raw.trim().replace("-", ""));
    }
}
