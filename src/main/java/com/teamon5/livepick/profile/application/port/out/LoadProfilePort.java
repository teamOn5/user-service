package com.teamon5.livepick.profile.application.port.out;

import com.teamon5.livepick.profile.domain.model.Profile;
import com.teamon5.livepick.profile.domain.model.ProfileType;
import java.util.Optional;

public interface LoadProfilePort {

    Optional<Profile> findByAccountUuid(String accountUuid, ProfileType type);

    boolean nicknameTakenByOther(String nickname, String accountUuid);
}
