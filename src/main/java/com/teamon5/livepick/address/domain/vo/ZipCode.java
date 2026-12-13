package com.teamon5.livepick.address.domain.vo;

import com.msa.common.core.error.BusinessException;
import com.teamon5.livepick.address.domain.exception.AddressErrorCode;
import java.util.regex.Pattern;

public record ZipCode(String value) {

    private static final Pattern PATTERN = Pattern.compile("^\\d{5}$");

    public ZipCode {
        if (value == null || !PATTERN.matcher(value).matches()) {
            throw new BusinessException(AddressErrorCode.INVALID_ADDRESS, "zipCode");
        }
    }

    public static ZipCode of(String raw) {
        return new ZipCode(raw == null ? null : raw.trim());
    }
}
