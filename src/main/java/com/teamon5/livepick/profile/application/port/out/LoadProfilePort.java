package com.teamon5.livepick.profile.application.port.out;

import com.teamon5.livepick.profile.domain.model.Profile;
import com.teamon5.livepick.profile.domain.model.ProfileType;
import java.util.Optional;

public interface LoadProfilePort {

    Optional<Profile> findByAccountUuid(String accountUuid, ProfileType type);

    // 트랜잭션이 끝날 때까지 프로필 행을 잠근다. 같은 계정의 수정이 서로 덮어쓰지 않게 한다.
    Optional<Profile> lockByAccountUuid(String accountUuid, ProfileType type);

    boolean nicknameTakenByOther(String nickname, String accountUuid);
}
