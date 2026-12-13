package com.teamon5.livepick.profile.application.port.in;

import com.teamon5.livepick.profile.application.view.ProfileView;
import com.teamon5.livepick.profile.domain.model.ProfileType;
import com.teamon5.livepick.profile.domain.vo.AccountUuid;

public interface GetProfileUseCase {

    ProfileView getMine(AccountUuid accountUuid, ProfileType type);
}
