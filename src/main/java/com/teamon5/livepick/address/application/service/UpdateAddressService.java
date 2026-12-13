package com.teamon5.livepick.address.application.service;

import com.teamon5.livepick.address.application.port.in.UpdateAddressUseCase;
import com.teamon5.livepick.address.application.port.out.AccountLockPort;
import com.teamon5.livepick.address.application.port.out.LoadAddressBookPort;
import com.teamon5.livepick.address.application.port.out.SaveAddressBookPort;
import com.teamon5.livepick.address.application.view.AddressView;
import com.teamon5.livepick.address.domain.model.Address;
import com.teamon5.livepick.address.domain.model.AddressBook;
import com.teamon5.livepick.address.domain.model.AddressDetails;
import java.time.Instant;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class UpdateAddressService implements UpdateAddressUseCase {

    private final AccountLockPort accountLockPort;
    private final LoadAddressBookPort loadAddressBookPort;
    private final SaveAddressBookPort saveAddressBookPort;

    public UpdateAddressService(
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
    public AddressView update(Command command) {
        AddressDetails details = AddressDetails.of(
                command.kind(),
                command.label(),
                command.recipientName(),
                command.phone(),
                command.zipCode(),
                command.address1(),
                command.address2(),
                command.deliveryMemo()
        );
        accountLockPort.lock(command.accountUuid());
        AddressBook book = loadAddressBookPort.load(command.accountUuid());
        Address address = book.update(command.addressUuid(), details, command.makeDefault(), Instant.now());
        saveAddressBookPort.save(book);
        return AddressView.from(address);
    }
}
