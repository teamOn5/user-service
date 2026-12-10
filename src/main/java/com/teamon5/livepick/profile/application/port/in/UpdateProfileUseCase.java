package com.teamon5.livepick.profile.application.port.in;

import com.teamon5.livepick.profile.application.view.ProfileView;
import com.teamon5.livepick.profile.domain.model.ProfileType;
import com.teamon5.livepick.profile.domain.vo.AccountUuid;

public interface UpdateProfileUseCase {

    ProfileView update(Command command);

    // null 인 값은 바꾸지 않는다.
    record Command(
            AccountUuid accountUuid,
            ProfileType type,
            String nickname,
            String displayName,
            String imageRef,
            String contact
    ) {
    }
}
