package com.teamon5.livepick.application.service;

import com.msa.common.core.error.BusinessException;
import com.teamon5.livepick.application.port.in.GetProfileUseCase;
import com.teamon5.livepick.application.port.out.LoadProfilePort;
import com.teamon5.livepick.application.view.ProfileView;
import com.teamon5.livepick.domain.exception.ProfileErrorCode;
import com.teamon5.livepick.domain.vo.AccountUuid;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class GetProfileService implements GetProfileUseCase {

    private final LoadProfilePort loadProfilePort;

    public GetProfileService(LoadProfilePort loadProfilePort) {
        this.loadProfilePort = loadProfilePort;
    }

    @Override
    @Transactional(readOnly = true)
    public ProfileView getMine(AccountUuid accountUuid) {
        return loadProfilePort.findByAccountUuid(accountUuid.value())
                .map(ProfileView::from)
                .orElseThrow(() -> new BusinessException(ProfileErrorCode.PROFILE_NOT_FOUND, "missing-profile-row"));
    }
}
