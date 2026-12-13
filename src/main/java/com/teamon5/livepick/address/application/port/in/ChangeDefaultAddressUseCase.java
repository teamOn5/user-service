package com.teamon5.livepick.address.application.port.in;

import com.teamon5.livepick.address.application.view.AddressView;
import com.teamon5.livepick.profile.domain.vo.AccountUuid;

public interface ChangeDefaultAddressUseCase {

    AddressView changeDefault(AccountUuid accountUuid, String addressUuid);
}
