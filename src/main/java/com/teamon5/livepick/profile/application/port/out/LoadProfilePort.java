package com.teamon5.livepick.profile.application.port.out;

import com.teamon5.livepick.profile.domain.model.Profile;
import java.util.Optional;

public interface LoadProfilePort {

    Optional<Profile> findByAccountUuid(String accountUuid);

    boolean nicknameTakenByOther(String nickname, String accountUuid);
}
