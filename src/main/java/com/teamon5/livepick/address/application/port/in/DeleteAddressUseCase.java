package com.teamon5.livepick.address.application.port.in;

import com.teamon5.livepick.profile.domain.vo.AccountUuid;

public interface DeleteAddressUseCase {

    void delete(AccountUuid accountUuid, String addressUuid);
}
