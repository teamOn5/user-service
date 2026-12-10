package com.teamon5.livepick.profile.application.service;

import com.teamon5.livepick.profile.application.port.in.CheckNicknameUseCase;
import com.teamon5.livepick.profile.application.port.out.LoadProfilePort;
import com.teamon5.livepick.profile.application.view.NicknameAvailabilityView;
import com.teamon5.livepick.profile.domain.vo.AccountUuid;
import com.teamon5.livepick.profile.domain.vo.Nickname;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

// 확인은 예약이 아니다. 저장할 때 공용 등록 PK 로 다시 막는다.
@Service
public class CheckNicknameService implements CheckNicknameUseCase {

    private final LoadProfilePort loadProfilePort;

    public CheckNicknameService(LoadProfilePort loadProfilePort) {
        this.loadProfilePort = loadProfilePort;
    }

    @Override
    @Transactional(readOnly = true)
    public NicknameAvailabilityView check(AccountUuid accountUuid, String nickname) {
        Nickname candidate = Nickname.of(nickname);
        boolean taken = loadProfilePort.nicknameTakenByOther(candidate.value(), accountUuid.value());
        return new NicknameAvailabilityView(candidate.value(), !taken);
    }
}
