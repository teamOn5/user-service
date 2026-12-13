package com.teamon5.livepick.address.domain.model;

import com.msa.common.core.error.BusinessException;
import com.teamon5.livepick.address.domain.exception.AddressErrorCode;
import com.teamon5.livepick.address.domain.vo.RecipientPhone;
import com.teamon5.livepick.address.domain.vo.ZipCode;
import java.util.Objects;

// 사용자가 입력해 바꿀 수 있는 배송지 값. 기본 여부와 시각은 Address가 가진다.
public record AddressDetails(
        AddressKind kind,
        String label,
        String recipientName,
        RecipientPhone phone,
        ZipCode zipCode,
        String address1,
        String address2,
        String deliveryMemo
) {

    private static final int LABEL_MAX = 10;
    private static final int RECIPIENT_NAME_MAX = 20;
    private static final int ADDRESS1_MAX = 200;
    private static final int ADDRESS2_MAX = 100;
    private static final int DELIVERY_MEMO_MAX = 50;

    public AddressDetails {
        Objects.requireNonNull(kind, "kind");
        Objects.requireNonNull(phone, "phone");
        Objects.requireNonNull(zipCode, "zipCode");
        label = required(label, LABEL_MAX, "label");
        recipientName = required(recipientName, RECIPIENT_NAME_MAX, "recipientName");
        address1 = required(address1, ADDRESS1_MAX, "address1");
        address2 = optional(address2, ADDRESS2_MAX, "address2");
        deliveryMemo = optional(deliveryMemo, DELIVERY_MEMO_MAX, "deliveryMemo");
        if (address2 == null) {
            address2 = "";
        }
    }

    public static AddressDetails of(
            String kind,
            String label,
            String recipientName,
            String phone,
            String zipCode,
            String address1,
            String address2,
            String deliveryMemo
    ) {
        return new AddressDetails(
                AddressKind.from(kind),
                label,
                recipientName,
                RecipientPhone.of(phone),
                ZipCode.of(zipCode),
                address1,
                address2,
                deliveryMemo
        );
    }

    private static String required(String value, int max, String field) {
        String trimmed = optional(value, max, field);
        if (trimmed == null) {
            throw new BusinessException(AddressErrorCode.INVALID_ADDRESS, field);
        }
        return trimmed;
    }

    private static String optional(String value, int max, String field) {
        if (value == null || value.isBlank()) {
            return null;
        }
        String trimmed = value.trim();
        if (trimmed.length() > max || trimmed.indexOf('\n') >= 0 || trimmed.indexOf('\r') >= 0) {
            throw new BusinessException(AddressErrorCode.INVALID_ADDRESS, field);
        }
        return trimmed;
    }
}
