package com.teamon5.livepick.profile.application.port.in;

import com.teamon5.livepick.profile.application.view.ProfileView;

public interface OpenProfileUseCase {

    ProfileView open(Command command);

    record Command(String accountUuid, String accountRole, String nickname, String displayName, String contact) {
    }
}
