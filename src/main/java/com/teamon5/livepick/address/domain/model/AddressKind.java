package com.teamon5.livepick.address.domain.model;

import com.msa.common.core.error.BusinessException;
import com.teamon5.livepick.address.domain.exception.AddressErrorCode;

public enum AddressKind {
    HOME,
    OFFICE,
    ETC;

    public static AddressKind from(String raw) {
        if (raw != null) {
            for (AddressKind kind : values()) {
                if (kind.name().equals(raw.trim())) {
                    return kind;
                }
            }
        }
        throw new BusinessException(AddressErrorCode.INVALID_ADDRESS, "kind");
    }
}
