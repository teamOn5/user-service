package com.teamon5.livepick.profile.adapter.out.persistence;

import jakarta.persistence.LockModeType;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;

public interface ProfileJpaRepository extends JpaRepository<ProfileJpaEntity, Long> {

    Optional<ProfileJpaEntity> findByAccountUuid(String accountUuid);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<ProfileJpaEntity> findLockedByAccountUuid(String accountUuid);
}
