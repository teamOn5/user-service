package com.teamon5.livepick.address.application.service;

import com.teamon5.livepick.address.application.port.in.GetAddressesUseCase;
import com.teamon5.livepick.address.application.port.out.LoadAddressBookPort;
import com.teamon5.livepick.address.application.view.AddressView;
import com.teamon5.livepick.profile.domain.vo.AccountUuid;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class GetAddressesService implements GetAddressesUseCase {

    private final LoadAddressBookPort loadAddressBookPort;

    public GetAddressesService(LoadAddressBookPort loadAddressBookPort) {
        this.loadAddressBookPort = loadAddressBookPort;
    }

    @Override
    @Transactional(readOnly = true)
    public List<AddressView> getAll(AccountUuid accountUuid) {
        return loadAddressBookPort.load(accountUuid).addresses().stream()
                .map(AddressView::from)
                .toList();
    }
}
