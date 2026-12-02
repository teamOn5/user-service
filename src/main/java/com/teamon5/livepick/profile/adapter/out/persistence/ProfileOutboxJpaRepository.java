package com.teamon5.livepick.profile.adapter.out.persistence;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ProfileOutboxJpaRepository extends JpaRepository<ProfileOutboxJpaEntity, Long> {

    List<ProfileOutboxJpaEntity> findByAggregateIdOrderByIdAsc(String aggregateId);
}
