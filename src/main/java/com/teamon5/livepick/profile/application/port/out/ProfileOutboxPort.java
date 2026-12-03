package com.teamon5.livepick.profile.application.port.out;

import com.teamon5.livepick.profile.domain.event.ProfileEvent;

public interface ProfileOutboxPort {

    void append(ProfileEvent event);
}
