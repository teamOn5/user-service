package com.teamon5.livepick.profile.application.port.in;

import com.teamon5.livepick.profile.application.view.NicknameAvailabilityView;
import com.teamon5.livepick.profile.domain.vo.AccountUuid;

public interface CheckNicknameUseCase {

    NicknameAvailabilityView check(AccountUuid accountUuid, String nickname);
}
