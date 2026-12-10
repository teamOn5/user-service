package com.teamon5.livepick.application.port.out;

import com.teamon5.livepick.domain.event.ProfileEvent;

public interface ProfileOutboxPort {

    void append(ProfileEvent event);
}
