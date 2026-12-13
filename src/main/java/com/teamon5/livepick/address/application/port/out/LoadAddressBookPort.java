package com.teamon5.livepick.address.application.port.out;

import com.teamon5.livepick.address.domain.model.AddressBook;
import com.teamon5.livepick.profile.domain.vo.AccountUuid;

public interface LoadAddressBookPort {

    AddressBook load(AccountUuid accountUuid);
}
