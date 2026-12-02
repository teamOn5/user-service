package com.teamon5.livepick.profile.application.port.out;

import com.teamon5.livepick.profile.domain.model.Profile;

public interface SaveProfilePort {

    void save(Profile profile);
}
