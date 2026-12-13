package com.teamon5.livepick.profile.application.port.out;

import com.teamon5.livepick.profile.domain.model.Profile;
import com.teamon5.livepick.profile.domain.model.ProfileType;
import java.util.Optional;

public interface LoadProfilePort {

    // 잠그지 않고 읽는다. 없는 행을 잠그면 갭 락이 생겨 동시 개설끼리 교착될 수 있어 개설 확인에 쓴다.
    Optional<Profile> findByAccountUuid(String accountUuid, ProfileType type);

    // 트랜잭션이 끝날 때까지 프로필 행을 잠근다. 같은 계정의 수정이 서로 덮어쓰지 않게 한다.
    // SELLER 인데 판매자 프로필이 없고 같은 계정의 구매자 프로필이 있으면(역할 없이 열린 기존 가입분)
    // 그 행을 판매자 테이블로 옮긴 뒤 돌려준다.
    Optional<Profile> lockByAccountUuid(String accountUuid, ProfileType type);

    boolean nicknameTakenByOther(String nickname, String accountUuid);
}
