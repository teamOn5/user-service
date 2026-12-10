package com.teamon5.livepick.application.port.in;

import com.teamon5.livepick.application.view.ProfileView;
import com.teamon5.livepick.domain.vo.AccountUuid;

public interface GetProfileUseCase {

    ProfileView getMine(AccountUuid accountUuid);
}
