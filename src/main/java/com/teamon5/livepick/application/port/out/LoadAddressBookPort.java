package com.teamon5.livepick.application.port.out;

import com.teamon5.livepick.domain.model.AddressBook;
import com.teamon5.livepick.domain.vo.AccountUuid;

public interface LoadAddressBookPort {

    AddressBook load(AccountUuid accountUuid);
}
