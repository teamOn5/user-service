package com.teamon5.livepick.profile.application.service;

import com.msa.common.core.error.BusinessException;
import com.teamon5.livepick.profile.application.port.in.GetProfileUseCase;
import com.teamon5.livepick.profile.application.port.out.LoadProfilePort;
import com.teamon5.livepick.profile.application.view.ProfileView;
import com.teamon5.livepick.profile.domain.exception.ProfileErrorCode;
import com.teamon5.livepick.profile.domain.model.ProfileType;
import com.teamon5.livepick.profile.domain.vo.AccountUuid;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class GetProfileService implements GetProfileUseCase {

    private final LoadProfilePort loadProfilePort;

    public GetProfileService(LoadProfilePort loadProfilePort) {
        this.loadProfilePort = loadProfilePort;
    }

    @Override
    // 판매자 프로필을 옮길 수 있어 읽기 전용이 아니다 (LoadProfilePort.lockByAccountUuid).
    @Transactional
    public ProfileView getMine(AccountUuid accountUuid, ProfileType type) {
        return loadProfilePort.lockByAccountUuid(accountUuid.value(), type)
                .map(ProfileView::from)
                .orElseThrow(() -> new BusinessException(ProfileErrorCode.PROFILE_NOT_FOUND, "missing-profile-row"));
    }
}
