package com.teamon5.livepick.address.application.service;

import com.teamon5.livepick.address.application.port.in.DeleteAddressUseCase;
import com.teamon5.livepick.address.application.port.out.AccountLockPort;
import com.teamon5.livepick.address.application.port.out.LoadAddressBookPort;
import com.teamon5.livepick.address.application.port.out.SaveAddressBookPort;
import com.teamon5.livepick.address.domain.model.AddressBook;
import com.teamon5.livepick.profile.domain.vo.AccountUuid;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class DeleteAddressService implements DeleteAddressUseCase {

    private final AccountLockPort accountLockPort;
    private final LoadAddressBookPort loadAddressBookPort;
    private final SaveAddressBookPort saveAddressBookPort;

    public DeleteAddressService(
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
    public void delete(AccountUuid accountUuid, String addressUuid) {
        accountLockPort.lock(accountUuid);
        AddressBook book = loadAddressBookPort.load(accountUuid);
        book.remove(addressUuid);
        saveAddressBookPort.save(book);
    }
}
