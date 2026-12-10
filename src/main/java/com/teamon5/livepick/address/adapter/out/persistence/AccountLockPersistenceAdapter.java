package com.teamon5.livepick.address.adapter.out.persistence;

import com.msa.common.core.error.BusinessException;
import com.teamon5.livepick.address.application.port.out.AccountLockPort;
import com.teamon5.livepick.profile.domain.exception.ProfileErrorCode;
import com.teamon5.livepick.profile.domain.vo.AccountUuid;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import java.util.List;
import org.springframework.stereotype.Component;

// 배송지가 0개일 때도 잡을 행이 있도록 계정마다 하나뿐인 프로필 행을 잠근다.
@Component
public class AccountLockPersistenceAdapter implements AccountLockPort {

    // 계정의 프로필은 구매자·판매자 테이블 중 한 곳에 있다. 같은 순서로 잠가 프로필 옮기기와 줄 세운다.
    private static final List<String> LOCK_PROFILE_ROWS = List.of(
            "SELECT id FROM user_profiles WHERE account_uuid = :accountUuid FOR UPDATE",
            "SELECT id FROM seller_profiles WHERE account_uuid = :accountUuid FOR UPDATE"
    );

    @PersistenceContext
    private EntityManager entityManager;

    @Override
    public void lock(AccountUuid accountUuid) {
        boolean found = false;
        for (String query : LOCK_PROFILE_ROWS) {
            found |= !entityManager.createNativeQuery(query)
                    .setParameter("accountUuid", accountUuid.value())
                    .getResultList()
                    .isEmpty();
        }
        if (!found) {
            throw new BusinessException(ProfileErrorCode.PROFILE_NOT_FOUND, "address lock");
        }
    }
}
