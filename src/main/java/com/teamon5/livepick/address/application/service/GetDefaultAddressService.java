package com.teamon5.livepick.address.application.service;

import com.msa.common.core.error.BusinessException;
import com.teamon5.livepick.address.application.port.in.GetDefaultAddressUseCase;
import com.teamon5.livepick.address.application.port.out.LoadAddressBookPort;
import com.teamon5.livepick.address.application.view.AddressView;
import com.teamon5.livepick.address.domain.exception.AddressErrorCode;
import com.teamon5.livepick.profile.domain.vo.AccountUuid;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class GetDefaultAddressService implements GetDefaultAddressUseCase {

    private final LoadAddressBookPort loadAddressBookPort;

    public GetDefaultAddressService(LoadAddressBookPort loadAddressBookPort) {
        this.loadAddressBookPort = loadAddressBookPort;
    }

    @Override
    @Transactional(readOnly = true)
    public AddressView getDefault(AccountUuid accountUuid) {
        return loadAddressBookPort.load(accountUuid).defaultAddress()
                .map(AddressView::from)
                .orElseThrow(() -> new BusinessException(AddressErrorCode.ADDRESS_NOT_FOUND, "default"));
    }
}
