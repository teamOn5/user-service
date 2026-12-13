package com.teamon5.livepick.address.application.port.out;

import com.teamon5.livepick.profile.domain.vo.AccountUuid;

public interface AccountLockPort {

    // 호출한 트랜잭션이 끝날 때까지 같은 계정의 배송지 변경을 한 줄로 세운다. 프로필이 없으면 PROFILE4040.
    void lock(AccountUuid accountUuid);
}
