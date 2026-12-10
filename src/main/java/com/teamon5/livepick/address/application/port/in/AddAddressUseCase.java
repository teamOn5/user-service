package com.teamon5.livepick.address.application.port.in;

import com.teamon5.livepick.address.application.view.AddressView;
import com.teamon5.livepick.profile.domain.vo.AccountUuid;

public interface AddAddressUseCase {

    AddressView add(Command command);

    record Command(
            AccountUuid accountUuid,
            String kind,
            String label,
            String recipientName,
            String phone,
            String zipCode,
            String address1,
            String address2,
            String deliveryMemo,
            boolean makeDefault
    ) {
    }
}
