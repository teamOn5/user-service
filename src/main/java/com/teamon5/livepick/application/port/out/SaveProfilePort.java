package com.teamon5.livepick.application.port.out;

import com.teamon5.livepick.domain.model.Profile;

public interface SaveProfilePort {

    void save(Profile profile);
}
