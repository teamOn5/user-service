package com.teamon5.livepick.address.application.service;

import com.teamon5.livepick.address.application.port.in.ChangeDefaultAddressUseCase;
import com.teamon5.livepick.address.application.port.out.AccountLockPort;
import com.teamon5.livepick.address.application.port.out.LoadAddressBookPort;
import com.teamon5.livepick.address.application.port.out.SaveAddressBookPort;
import com.teamon5.livepick.address.application.view.AddressView;
import com.teamon5.livepick.address.domain.model.Address;
import com.teamon5.livepick.address.domain.model.AddressBook;
import com.teamon5.livepick.profile.domain.vo.AccountUuid;
import java.time.Instant;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ChangeDefaultAddressService implements ChangeDefaultAddressUseCase {

    private final AccountLockPort accountLockPort;
    private final LoadAddressBookPort loadAddressBookPort;
    private final SaveAddressBookPort saveAddressBookPort;

    public ChangeDefaultAddressService(
            AccountLockPort accountLockPort,
            LoadAddressBookPort loadAddressBookPort,
            SaveAddressBookPort saveAddressBookPort
    ) {
        this.accountLockPort = accountLockPort;
        this.loadAddressBookPort = loadAddressBookPort;
        this.saveAddressBookPort = saveAddressBookPort;
    }

    @Override
    @Transactional
    public AddressView changeDefault(AccountUuid accountUuid, String addressUuid) {
        accountLockPort.lock(accountUuid);
        AddressBook book = loadAddressBookPort.load(accountUuid);
        Address address = book.changeDefault(addressUuid, Instant.now());
        saveAddressBookPort.save(book);
        return AddressView.from(address);
    }
}
