package com.teamon5.livepick.address.adapter.out.persistence;

import com.msa.common.core.error.BusinessException;
import com.teamon5.livepick.address.application.port.out.AccountLockPort;
import com.teamon5.livepick.profile.domain.exception.ProfileErrorCode;
import com.teamon5.livepick.profile.domain.vo.AccountUuid;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.springframework.stereotype.Component;

// 배송지가 0개일 때도 잡을 행이 있도록 계정마다 하나뿐인 프로필 행을 잠근다.
@Component
public class AccountLockPersistenceAdapter implements AccountLockPort {

    private static final String LOCK_PROFILE_ROW =
            "SELECT id FROM user_profiles WHERE account_uuid = :accountUuid FOR UPDATE";

    @PersistenceContext
    private EntityManager entityManager;

    @Override
    public void lock(AccountUuid accountUuid) {
        boolean found = !entityManager.createNativeQuery(LOCK_PROFILE_ROW)
                .setParameter("accountUuid", accountUuid.value())
                .getResultList()
                .isEmpty();
        if (!found) {
            throw new BusinessException(ProfileErrorCode.PROFILE_NOT_FOUND, "address lock");
        }
    }
}
