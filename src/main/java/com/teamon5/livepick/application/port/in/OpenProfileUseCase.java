package com.teamon5.livepick.application.port.in;

import com.teamon5.livepick.application.view.ProfileView;

public interface OpenProfileUseCase {

    ProfileView open(Command command);

    record Command(String accountUuid, String nickname, String displayName, String contact) {
    }
}
