package com.teamon5.livepick.application.port.in;

import com.teamon5.livepick.application.view.ProfileView;
import com.teamon5.livepick.domain.vo.AccountUuid;

public interface UpdateProfileUseCase {

    ProfileView update(Command command);

    record Command(
            AccountUuid accountUuid,
            String nickname,
            String displayName,
            String imageRef,
            String contact
    ) {
    }
}
