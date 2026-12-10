package com.teamon5.livepick.address.application.view;

import com.teamon5.livepick.address.domain.model.Address;
import com.teamon5.livepick.address.domain.model.AddressDetails;
import java.time.Instant;

public record AddressView(
        String addressUuid,
        String kind,
        String label,
        String recipientName,
        String phone,
        String zipCode,
        String address1,
        String address2,
        String deliveryMemo,
        boolean isDefault,
        Instant updatedAt
) {

    public static AddressView from(Address address) {
        AddressDetails details = address.details();
        return new AddressView(
                address.addressUuid(),
                details.kind().name(),
                details.label(),
                details.recipientName(),
                details.phone().value(),
                details.zipCode().value(),
                details.address1(),
                details.address2(),
                details.deliveryMemo(),
                address.isDefault(),
                address.updatedAt()
        );
    }
}
