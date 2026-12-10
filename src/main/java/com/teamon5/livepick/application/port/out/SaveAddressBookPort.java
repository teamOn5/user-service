package com.teamon5.livepick.application.port.out;

import com.teamon5.livepick.domain.model.AddressBook;

public interface SaveAddressBookPort {

    // 묶음에 없는 배송지는 지우고, 있는 배송지는 추가·수정한다.
    void save(AddressBook addressBook);
}
