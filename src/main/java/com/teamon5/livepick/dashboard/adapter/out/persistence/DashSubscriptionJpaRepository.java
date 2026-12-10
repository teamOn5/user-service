package com.teamon5.livepick.dashboard.adapter.out.persistence;

import org.springframework.data.jpa.repository.JpaRepository;

public interface DashSubscriptionJpaRepository
        extends JpaRepository<DashSubscriptionJpaEntity, DashSubscriptionJpaEntity.Key> {

    long countByIdAccountUuidAndStatus(String accountUuid, String status);
}
