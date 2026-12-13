package com.teamon5.livepick.profile.adapter.out.persistence;

import jakarta.persistence.LockModeType;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;

public interface SellerProfileJpaRepository extends JpaRepository<SellerProfileJpaEntity, Long> {

    Optional<SellerProfileJpaEntity> findByAccountUuid(String accountUuid);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<SellerProfileJpaEntity> findLockedByAccountUuid(String accountUuid);
}
