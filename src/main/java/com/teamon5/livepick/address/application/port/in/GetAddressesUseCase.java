package com.teamon5.livepick.address.application.port.in;

import com.teamon5.livepick.address.application.view.AddressView;
import com.teamon5.livepick.profile.domain.vo.AccountUuid;
import java.util.List;

public interface GetAddressesUseCase {

    // 기본 배송지가 먼저, 나머지는 등록 순.
    List<AddressView> getAll(AccountUuid accountUuid);
}
